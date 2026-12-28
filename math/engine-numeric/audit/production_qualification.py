"""Production B1 adapter, pending independent activation and Director trust setup."""

import base64
from contextlib import contextmanager
import csv
from datetime import datetime, timedelta, timezone
import io
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import time
from xml.etree import ElementTree
from zipfile import ZipFile

from api24_gate import AUDIT, MODULE, blob_id, read_policy, read_sources
from qualification_capture import capture_classes, require_absent_output
from director_records import DECISIONS, RECORD_FILES, REGISTER, require_records
from qualification_guard import (CACHE_ENTRY, DISTRIBUTION, GIT, GUARD, WRAPPER, WRAPPER_JAR, child_environment,
                                 distribution_digest, encoded, ensure_no_implicit_init, file_digest, git, now,
                                 parse_canonical, parse_object, read_control, require,
                                 safe_path, save_json, sha, snapshot, workspace_state)
from qualification_plan import CLEANUP, HEX40, HEX64, OBSERVER, SUFFIX, WORKSPACE, validate_plan

# Provision only via a separately reviewed change after the Director supplies
# the certificate pin out of band. No caller, file or environment override.
PRODUCTION_ENABLED = False
DIRECTOR_CERT_SHA256 = None
MISSION = "CAL-P05-B1-LOCAL-QUALIFICATION"
ROOT = Path(WORKSPACE)
GRADLE_USER_HOME = Path(r"D:\Development\Caches\Gradle")
GRADLE_DISTRIBUTION = GRADLE_USER_HOME / CACHE_ENTRY / DISTRIBUTION
JDK = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot")
SDK = Path(r"D:\Development\Android\Sdk")
SYSTEM = Path(r"C:\Windows\System32")
POWERSHELL = SYSTEM / "WindowsPowerShell/v1.0/powershell.exe"
VERIFIER = "gradle/qualification/p05-b1-verify-director.ps1"
VERIFIER_PIN = "9f0f392ce845972c2b55767da1820502706e04f7754fa613a77c024d0f238a08"
BUILD_SETTINGS_PIN = "a6d4e44116173324ee6cb0f6065409e1c215c447668830b7e711f5244c495625"
API_XML_PIN = "923f7e6367759e127679b6b5a4156ee801100e3cc07dc1d99cb811e791e45435"
CLEANUP_PIN = "fc99acf4d8dd245c225671c8ee947ec6f67a9c0d1fa785606048c5fd96c39fa5"
WRAPPER_JAR_PIN = "498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17"
LOCK_BLOB = "442de5663dae31573d83108f18103c7dab66e02f"
# The whole class tree must be absent before a compile stage; capture reads main.
CLASSES_ROOT = Path("math/engine-numeric/build/classes")
CLASSES_PATH = CLASSES_ROOT / "kotlin/main"
# Largest accepted disagreement between wall-clock and monotonic durations.
CLOCK_TOLERANCE_NS = 1_000_000_000
# A signed order is a short-lived permission for one stage.
MAX_ORDER_VALIDITY = timedelta(hours=24)
CONTROL_FILES = frozenset(("director.json", "director.p7s", "plan.json", "preflight.json")) | RECORD_FILES
HISTORICAL_ALTERNATE = ("com.android.tools.build:transform-api:2.0.0-deprecated-use-gradle-api/"
                        "transform-api-2.0.0-deprecated-use-gradle-api.jar")
HISTORICAL_ALTERNATE_SHA256 = "e8b4151ae1679f1abe7a14ee371ac9b3c651ae7b63290d1f586bdd0f78face9a"
GUARD_MARKERS = ("SuperPower: shared-cache cleanup disabled for this invocation",
                 "B1: offline=true buildCache=false configurationCacheRequested=false",
                 "B1: exact approved task graph; no KAPT/KSP")
IDENTITIES = ("planSha256", "preflightSha256", "guardSha256", "observerSha256",
              "cleanupSha256", "wrapperSha256", "distributionSha256", "environmentSha256",
              "executablesSha256", "commandSha256")
ORDER_FIELDS = {*IDENTITIES, "schema", "kind", "mission", "stage", "authorizationId", "workspace",
                "executor", "executorSid", "launchCommit", "launchTree", "validFromUtc", "validUntilUtc",
                "receipt", *DECISIONS}


def exact_path(path):
    checked = safe_path(path)
    require(str(checked) == str(checked.resolve(strict=True)), "case or alternate path alias")
    return checked


def verify_cms(payload, signature, pin, script):
    """Use pinned-certificate verification from the OS .NET CMS implementation."""
    require(isinstance(pin, str) and HEX64.fullmatch(pin), "Director trust anchor is not provisioned")
    require(0 < len(payload) <= 262144 and 0 < len(signature) <= 262144, "invalid Director envelope size")
    require(file_digest(exact_path(script)) == VERIFIER_PIN, "reviewed CMS verifier differs")
    request = encoded({"payload": base64.b64encode(payload).decode("ascii"),
                       "signature": base64.b64encode(signature).decode("ascii"), "pin": pin})
    # The verifier runs without a profile and receives no arbitrary commands.
    env = {"SystemRoot": str(SYSTEM.parent), "WINDIR": str(SYSTEM.parent), "PATH": str(SYSTEM)}
    checked = subprocess.run([str(exact_path(POWERSHELL)), "-NoLogo", "-NoProfile", "-NonInteractive",
                              "-File", str(exact_path(script))], input=request, env=env,
                             capture_output=True, timeout=20, check=False)
    require(checked.returncode == 0 and checked.stdout.strip() == b"DIRECTOR_SIGNATURE_VERIFIED",
            "Director signature or trust anchor verification failed")


def order_timestamp(value):
    require(isinstance(value, str) and re.fullmatch(r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}Z", value),
            "authorization time must be UTC")
    return datetime.strptime(value, "%Y-%m-%dT%H:%M:%SZ").replace(tzinfo=timezone.utc)


def validate_order(raw, stage, principal, observed=None):
    """Check signed fields after signature verification. The SID is from Windows."""
    order = parse_canonical(raw, "Director order")
    require(set(order) == ORDER_FIELDS and type(order["schema"]) is int and order["schema"] == 1
            and order["kind"] == "DIRECTOR" and order["mission"] == MISSION, "invalid Director authority schema")
    require(type(order["stage"]) is int and order["stage"] == stage and stage in SUFFIX
            and order["workspace"] == WORKSPACE, "Director stage or workspace differs")
    require(isinstance(order["executor"], str) and re.fullmatch(r"[A-Za-z0-9_.\\-]{1,120}", order["executor"])
            and order["executor"].casefold() == principal[0].casefold()
            and isinstance(order["executorSid"], str) and re.fullmatch(r"S-1-(?:[0-9]+-)+[0-9]+", order["executorSid"])
            and order["executorSid"] == principal[1], "Director executor or Windows SID differs")
    require(isinstance(order["authorizationId"], str)
            and re.fullmatch(r"[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}", order["authorizationId"]),
            "invalid authorization identifier")
    require(all(isinstance(order[key], str) and HEX64.fullmatch(order[key]) for key in IDENTITIES)
            and all(isinstance(order[key], str) and HEX40.fullmatch(order[key])
                    for key in ("launchCommit", "launchTree")), "invalid Director digests or launch identity")
    require(order["receipt"] == f"tmp/p05-b1-qualification/stage-{stage}/invocation.receipt",
            "Director receipt path differs")
    point = datetime.now(timezone.utc) if observed is None else observed
    valid_from, valid_until = order_timestamp(order["validFromUtc"]), order_timestamp(order["validUntilUtc"])
    require(valid_until - valid_from <= MAX_ORDER_VALIDITY, "Director validity window exceeds one day")
    require(valid_from <= point < valid_until, "Director authority is outside its validity window")
    for field, (_, decision, subject) in DECISIONS.items():
        record = order[field]
        require(isinstance(record, dict) and set(record) == {"decision", "subject", "decisionId", "recordSha256"}
                and record["decision"] == decision and record["subject"] == subject
                and isinstance(record["decisionId"], str)
                and re.fullmatch(r"[A-Za-z0-9_./:-]{1,128}", record["decisionId"])
                and isinstance(record["recordSha256"], str) and HEX64.fullmatch(record["recordSha256"]),
                f"Director {field} missing or outside scope")
    return order


def require_canonical_workspace(script):
    """Path equality on Windows ignores case; the signed workspace does not."""
    require(str(Path.cwd()) == WORKSPACE and str(Path(script).resolve().parents[3]) == WORKSPACE
            and str(exact_path(ROOT)) == WORKSPACE, "wrong canonical production workspace")


def windows_query(tool, *args):
    executable = exact_path(SYSTEM / tool)
    env = {"SystemRoot": str(SYSTEM.parent), "WINDIR": str(SYSTEM.parent), "PATH": str(SYSTEM)}
    response = subprocess.run([str(executable), *args], env=env, capture_output=True, text=True,
                              timeout=12, check=False)
    require(response.returncode == 0, f"Windows {tool} could not establish host state")
    return list(csv.reader(io.StringIO(response.stdout)))


def windows_principal():
    rows = windows_query("whoami.exe", "/user", "/fo", "csv", "/nh")
    require(len(rows) == 1 and len(rows[0]) == 2, "unexpected Windows account identity")
    return tuple(rows[0])


def require_no_competing_processes(rows):
    blockers = {"java.exe", "javaw.exe", "gradle.exe", "kotlin.exe", "kotlinc.exe",
                "studio64.exe", "git.exe", "gradle-daemon.exe"}
    require(rows and all(len(row) >= 5 and row[1].strip().isdigit() for row in rows),
            "could not establish competing process inventory")
    require(not blockers.intersection(row[0].casefold() for row in rows),
            "competing build, IDE or Git process detected")


@contextmanager
def workspace_writer_lock(qualification_root):
    """Cooperative lock across stages. The file is retained after it unlocks."""
    import msvcrt

    lock = exact_path(qualification_root) / "workspace.lock"
    if os.path.lexists(lock):
        require(exact_path(lock).is_file() and lock.stat().st_nlink == 1, "unsafe workspace lock")
    with lock.open("a+b") as handle:
        exact_path(lock)
        handle.seek(0)
        try:
            msvcrt.locking(handle.fileno(), msvcrt.LK_NBLCK, 1)
        except OSError as error:
            raise ValueError("another qualification writer holds the workspace lock") from error
        try:
            yield
        finally:
            handle.seek(0)
            msvcrt.locking(handle.fileno(), msvcrt.LK_UNLCK, 1)


def require_unused(folder, order):
    require(set(child.name for child in exact_path(folder).iterdir()) == CONTROL_FILES,
            "stage evidence directory collision or consumed stage")
    for stage in SUFFIX:
        other_stage = folder.parent / f"stage-{stage}"
        if os.path.lexists(other_stage):
            exact_path(other_stage)
        receipt = other_stage / "invocation.receipt"
        if os.path.lexists(receipt):
            previous = parse_object(read_control(exact_path(receipt)))
            require(isinstance(previous.get("authorizationId"), str), "malformed prior receipt")
            require(previous["authorizationId"] != order["authorizationId"], "Director authorization replayed")


def native_command(argv):
    """Equivalent to the reviewed installed Gradle 8.9 native script, with no cmd.exe or bootstrap."""
    require(all(re.fullmatch(r"[A-Za-z0-9_.:/=\\-]+", value) for value in argv),
            "unexpected Gradle argument characters")
    java = exact_path(JDK / "bin/java.exe")
    launcher = exact_path(GRADLE_DISTRIBUTION / "lib/gradle-gradle-cli-main-8.9.jar")
    agent = exact_path(GRADLE_DISTRIBUTION / "lib/agents/gradle-instrumentation-agent-8.9.jar")
    return (str(java), "-Xmx64m", "-Xms64m", f"-javaagent:{agent}", "-Dorg.gradle.appname=gradle",
            "-classpath", str(launcher), "org.gradle.launcher.GradleMain", *argv)


def production_environment(inherited):
    temp = exact_path(ROOT / "tmp/os-tmp")
    candidate = child_environment(GRADLE_USER_HOME, temp, inherited)  # rejects option injection
    upper = {key.upper(): value for key, value in inherited.items()}
    require(not any(key.startswith(("GIT_", "PYTHON")) for key in upper), "unexpected Git or Python environment")
    fixed = {"JAVA_HOME": str(JDK), "JDK_HOME": str(JDK), "ANDROID_HOME": str(SDK),
             "ANDROID_SDK_ROOT": str(SDK), "GRADLE_USER_HOME": str(GRADLE_USER_HOME)}
    for key, expected in fixed.items():
        require(key not in upper or upper[key] == expected, f"unexpected {key}")
    for directory in (JDK, SDK, GRADLE_USER_HOME, SYSTEM):
        require(exact_path(directory).is_dir(), "approved environment path is unavailable")
    candidate.update(fixed, SYSTEMROOT=str(SYSTEM.parent), WINDIR=str(SYSTEM.parent),
                     COMSPEC=str(SYSTEM / "cmd.exe"), PATH=os.pathsep.join((str(JDK / "bin"), str(SYSTEM))))
    return candidate



def inspect_git_configuration(workspace):
    """Before Git can process a worktree, reject executable config indirection."""
    directory = exact_path(workspace / ".git")
    require(directory.is_dir(), "production requires the canonical Git directory")
    for alternate in ("config.worktree", "objects/info/alternates", "objects/info/http-alternates",
                      "info/grafts", "info/attributes", "commondir"):
        require(not os.path.lexists(directory / alternate), "unexpected Git config or object indirection")
    config = exact_path(directory / "config")
    env = {"SystemRoot": str(SYSTEM.parent), "WINDIR": str(SYSTEM.parent), "PATH": str(SYSTEM),
           "GIT_CONFIG_NOSYSTEM": "1", "GIT_CONFIG_GLOBAL": os.devnull}
    result = subprocess.run([str(exact_path(GIT)), "--no-replace-objects", "config", "--file",
                             str(config), "--no-includes", "--null", "--name-only", "--list"],
                            env=env, cwd=SYSTEM, capture_output=True, timeout=12, check=False)
    require(result.returncode == 0, "unable to inspect canonical Git configuration")
    allowed = {"core.repositoryformatversion", "core.filemode", "core.bare", "core.logallrefupdates",
               "core.symlinks", "core.ignorecase", "core.autocrlf", "core.safecrlf", "user.name",
               "user.email", "remote.origin.url", "remote.origin.fetch"}
    names = result.stdout.decode("utf-8").split("\0")[:-1]
    require(len(set(names)) == len(names) and all(key in allowed or re.fullmatch(
        r"branch\.[A-Za-z0-9_./-]+\.(?:remote|merge|vscode-merge-base)", key) for key in names),
        "unapproved Git configuration source or key")
    return file_digest(config)


def require_build_configuration(workspace, home, sdk):
    require(file_digest(workspace / "gradle.properties") == BUILD_SETTINGS_PIN,
            "reviewed Gradle JVM settings differ")
    require(not os.path.lexists(home / "gradle.properties"), "unapproved user Gradle properties")
    local = workspace / "local.properties"
    if os.path.lexists(local):
        content = read_control(exact_path(local)).decode("ascii")
        fields = [line.strip() for line in content.splitlines() if line.strip() and not line.lstrip().startswith(("#", "!"))]
        require(len(fields) == 1 and fields[0].startswith("sdk.dir="), "unexpected local Gradle properties")
        configured = fields[0][len("sdk.dir="):].replace(r"\:", ":").replace("\\\\", "\\")
        require(str(exact_path(Path(configured))) == str(sdk), "local SDK path differs")


def classify_cache_candidates(coordinate, pins, observed):
    """Separate pinned bytes from the documented, inert historical alternate."""
    require(pins <= observed.keys(), f"missing cached SHA-256 pin: {coordinate}")
    extra = observed.keys() - pins
    if extra:
        require(coordinate == HISTORICAL_ALTERNATE and extra == {HISTORICAL_ALTERNATE_SHA256},
                f"unreviewed cached alternate: {coordinate}")
        with ZipFile(observed[HISTORICAL_ALTERNATE_SHA256]) as archive:
            entries = [(part.filename, part.file_size) for part in archive.infolist()]
            require(entries == [("META-INF/", 0), ("META-INF/MANIFEST.MF", 25)]
                    and archive.read("META-INF/MANIFEST.MF") == b"Manifest-Version: 1.0\r\n\r\n",
                    "historical excluded alternate is not inert")
    return sorted(extra)


def cached_pin_inventory(home, verification_file):
    """Read installed artifacts only. Include excluded historical bytes separately."""
    document = ElementTree.parse(exact_path(verification_file))
    base = exact_path(home / "caches/modules-2/files-2.1")
    result, excluded = {}, {}
    for component in document.findall(".//{*}component"):
        coordinate = [component.attrib[key] for key in ("group", "name", "version")]
        require(all(re.fullmatch(r"[A-Za-z0-9_.+-]+", value) and value not in (".", "..")
                    for value in coordinate), "invalid pinned component identity")
        directory = exact_path(base.joinpath(*coordinate))
        for artifact in component.findall("{*}artifact"):
            name = artifact.attrib["name"]
            require(re.fullmatch(r"[A-Za-z0-9_.+-]+", name) and name not in (".", ".."),
                    "invalid pinned artifact name")
            pins = {checksum.attrib["value"] for checksum in artifact.findall("{*}sha256")}
            require(pins and all(HEX64.fullmatch(digest) for digest in pins), "missing approved cached SHA-256")
            candidates = [entry / name for entry in directory.iterdir() if os.path.lexists(entry / name)]
            observed = {file_digest(exact_path(candidate)): candidate for candidate in candidates}
            key = ":".join(coordinate) + "/" + name
            require(key not in result, "duplicate verification coordinate")
            alternate = classify_cache_candidates(key, pins, observed)
            if alternate:
                excluded[key] = alternate
            result[key] = sorted(pins)
    require(sum(len(pins) for pins in result.values()) == 598, "cached pin count differs from agreement")
    return {"approved": result, "excluded": excluded}


def artifact_inputs():
    xml = SDK / "platforms/android-36/data/api-versions.xml"
    jar = SDK / "platforms/android-36/android.jar"
    runtime = GRADLE_USER_HOME / (
        "caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.1.0/"
        "85f8b81009cda5890e54ba67d64b5e599c645020/kotlin-stdlib-2.1.0.jar")
    annotations = GRADLE_USER_HOME / (
        "caches/modules-2/files-2.1/org.jetbrains/annotations/13.0/"
        "919f0dfe192fb4e063e7dacadee7f8bb9a2672a9/annotations-13.0.jar")
    identities = parse_object(read_control(AUDIT / "source-identities.json"))
    paths = dict(apiSha256=xml, sdkSha256=jar, runtimeSha256=runtime, annotationsSha256=annotations)
    installed = {name: file_digest(exact_path(path)) for name, path in paths.items()}
    require(installed["apiSha256"] == API_XML_PIN and installed["runtimeSha256"] == identities["kotlinRuntime"]["sha256"]
            and installed["annotationsSha256"] == identities["annotationsRuntime"]["sha256"],
            "installed source audit inputs differ")
    policy = read_policy(parse_object(read_control(AUDIT / "platform-allowlist.json")))
    sources = read_sources(MODULE, identities, policy)
    return installed, identities, sources


def executable_inventory(command, workspace=ROOT):
    paths = {"java": Path(command[0]), "jvm": JDK / "bin/server/jvm.dll", "jdkImage": JDK / "lib/modules",
             "jdkRelease": JDK / "release", "cliJar": Path(command[6]),
             "agentJar": Path(command[3].removeprefix("-javaagent:")),
             "powershell": POWERSHELL, "python": Path(sys.executable), "git": GIT,
             "principal": SYSTEM / "whoami.exe", "processList": SYSTEM / "tasklist.exe",
             "directorVerifier": workspace / VERIFIER}
    return {name: file_digest(exact_path(path)) for name, path in paths.items()}


def require_stage_files(stage):
    lock = ROOT / "math/engine-numeric/gradle.lockfile"
    if stage == 3:
        require(not os.path.lexists(lock), "stage three requires a missing seventh lockfile")
    else:
        require(blob_id(read_control(exact_path(lock))) == LOCK_BLOB, "reviewed seventh lockfile missing or changed")
        require_absent_output(ROOT / CLASSES_ROOT)


def measure_inputs(stage, command, environment, expected_git_config=None):
    """Read this host's actual launch inputs, for preparing an order and for checking one."""
    require_stage_files(stage)
    # Compare a signed Git config digest before Git reads the worktree.
    git_config = inspect_git_configuration(ROOT)
    require(expected_git_config in (None, git_config), "canonical Git config digest differs")
    require_build_configuration(ROOT, GRADLE_USER_HOME, SDK)
    commit, tree, inputs = snapshot(ROOT, GRADLE_USER_HOME)
    require(inputs[CLEANUP] == CLEANUP_PIN and inputs[WRAPPER_JAR] == WRAPPER_JAR_PIN,
            "preserved cleanup or wrapper JAR differs")
    installed, identities, sources = artifact_inputs()
    executables = executable_inventory(command)
    cached_pins = cached_pin_inventory(GRADLE_USER_HOME, ROOT / "gradle/verification-metadata.xml")
    values = {"guardSha256": inputs[GUARD], "observerSha256": inputs[OBSERVER], "cleanupSha256": inputs[CLEANUP],
              "wrapperSha256": inputs[WRAPPER], "distributionSha256": inputs["distribution"],
              "environmentSha256": sha(encoded(environment)), "commandSha256": sha(encoded(command)),
              "executablesSha256": sha(encoded(executables))}
    preflight = {"schema": 1, "status": "PASS", "workspace": WORKSPACE, "stage": stage,
                 "launchCommit": commit, "launchTree": tree, "inputSha256": sha(encoded(inputs)),
                 "workspaceStateSha256": inputs["workspaceState"],
                 "executables": executables, "artifactInputs": installed,
                 "gitConfigSha256": git_config, "cachedPinsSha256": sha(encoded(cached_pins)),
                 "excludedCachedAlternates": cached_pins["excluded"]}
    require(all(shutil.disk_usage(drive).free >= 2 * 1024**3 for drive in ("C:\\", "D:\\")),
            "qualification disk space below protocol minimum")
    require_no_competing_processes(windows_query("tasklist.exe", "/fo", "csv", "/nh"))
    return values, preflight, installed, identities, sources


def verify_integrity(order, preflight, command, environment):
    """Reconcile actual bytes with the signed order and standalone preflight."""
    values, measured, installed, identities, sources = measure_inputs(
        order["stage"], command, environment, preflight.get("gitConfigSha256"))
    require((measured["launchCommit"], measured["launchTree"]) == (order["launchCommit"], order["launchTree"]),
            "actual launch commit/tree differs")
    require(all(values[key] == order[key] for key in values), "signed executable, environment or input identity differs")
    # Bytes, not values: Python holds True == 1 == 1.0.
    require(encoded(preflight) == encoded(measured), "signed preflight differs from actual inputs")
    return installed, identities, sources


def require_launch_state(folder, principal, controls, order, preflight, command, env):
    """Repeat the integrity checks right before the receipt, costliest first.

    This narrows the interval between check and use for cooperating tools. It
    cannot exclude a privileged process of the same user acting inside it.
    """
    stage = order["stage"]
    require(distribution_digest(ROOT, GRADLE_USER_HOME) == order["distributionSha256"],
            "distribution changed before spawn")
    require(executable_inventory(command) == preflight["executables"], "executable changed before spawn")
    require(all(file_digest(exact_path(ROOT / path)) == expected for path, expected in
                ((GUARD, order["guardSha256"]), (OBSERVER, order["observerSha256"]),
                 (CLEANUP, order["cleanupSha256"]), (WRAPPER, order["wrapperSha256"]),
                 (WRAPPER_JAR, WRAPPER_JAR_PIN))), "tracked launch input changed before spawn")
    require_build_configuration(ROOT, GRADLE_USER_HOME, SDK)
    ensure_no_implicit_init(GRADLE_USER_HOME)
    ensure_no_implicit_init(GRADLE_DISTRIBUTION)
    require(inspect_git_configuration(ROOT) == preflight["gitConfigSha256"],
            "canonical Git config changed before spawn")
    require(tuple(git(ROOT, "rev-parse", "HEAD", "HEAD^{tree}").splitlines()) ==
            (order["launchCommit"], order["launchTree"])
            and not git(ROOT, "status", "--porcelain=v1", "--untracked-files=all"),
            "worktree or launch identity changed before spawn")
    require(sha(encoded(command)) == order["commandSha256"]
            and sha(encoded(env)) == order["environmentSha256"], "launch command or environment changed")
    require_stage_files(stage)
    require(workspace_state(ROOT) == preflight["workspaceStateSha256"], "workspace inputs changed before spawn")
    require_unused(folder, order)
    require(all(read_control(folder / name) == contents for name, contents in controls),
            "authorization inputs changed before spawn")
    require_no_competing_processes(windows_query("tasklist.exe", "/fo", "csv", "/nh"))
    validate_order(dict(controls)["director.json"], stage, principal)


def require_consistent_clocks(start_ns, finish_ns, start_monotonic_ns, finish_monotonic_ns):
    """Output freshness compares wall-clock file times, so refuse a stepped clock."""
    drift = (finish_ns - start_ns) - (finish_monotonic_ns - start_monotonic_ns)
    require(finish_ns >= start_ns and abs(drift) <= CLOCK_TOLERANCE_NS,
            "wall clock changed during execution; output freshness cannot be established")


def require_stage_log(folder):
    markers = set()
    for name in ("stdout.log", "stderr.log"):
        with (folder / name).open("r", encoding="utf-8", errors="replace") as source:
            for line in source:
                if line.strip() in GUARD_MARKERS:
                    markers.add(line.strip())
                require(not line.lstrip().lower().startswith(("downloading ", "download ")), "build reported a download")
    require(markers == set(GUARD_MARKERS), "required Gradle guard markers missing")


def execute_once(folder, order, command, env, workspace, complete):
    """Persist the one-use receipt and preserve outcome evidence on every return."""
    exact_path(folder)
    try:
        receipt = (folder / "invocation.receipt").open("xb")
    except FileExistsError as error:
        raise ValueError("stage receipt already consumed") from error
    outcome = {"authorizationId": order["authorizationId"], "stage": order["stage"],
               "exitCode": None, "status": "INCOMPLETE", "startedUtc": now()}
    files = ("invocation.receipt", "stdout.log", "stderr.log", "output-capture.json",
             "output-measurements.json", "outcome.json")
    try:
        with receipt:
            receipt.write(encoded({"schema": 1, "authorizationId": order["authorizationId"],
                                   "stage": order["stage"], "launchCommit": order["launchCommit"],
                                   "launchTree": order["launchTree"], "planSha256": order["planSha256"],
                                   "preflightSha256": order["preflightSha256"],
                                   "directorOrderSha256": file_digest(folder / "director.json"),
                                   "directorSignatureSha256": file_digest(folder / "director.p7s"),
                                   "commandSha256": order["commandSha256"],
                                   "startedUtc": outcome["startedUtc"]}) + b"\n")
            receipt.flush()
            os.fsync(receipt.fileno())
        with (folder / "stdout.log").open("xb") as stdout, (folder / "stderr.log").open("xb") as stderr:
            start_monotonic_ns, start_ns = time.monotonic_ns(), time.time_ns()
            child = subprocess.run(command, env=env, cwd=workspace, stdin=subprocess.DEVNULL,
                                   stdout=stdout, stderr=stderr, shell=False, check=False)
            finish_ns, finish_monotonic_ns = time.time_ns(), time.monotonic_ns()
        outcome.update(exitCode=child.returncode, spawnStartNs=start_ns, childExitNs=finish_ns,
                       elapsedMonotonicNs=finish_monotonic_ns - start_monotonic_ns)
        if child.returncode == 0:
            require_consistent_clocks(start_ns, finish_ns, start_monotonic_ns, finish_monotonic_ns)
            complete(start_ns, finish_ns)
            outcome["status"] = "CAPTURED"
        else:
            outcome["status"] = "CHILD_FAILED"
        return child.returncode
    except BaseException as error:
        outcome["errorType"] = type(error).__name__
        raise
    finally:
        outcome["finishedUtc"] = now()
        save_json(folder / "outcome.json", outcome)
        save_json(folder / "evidence-inventory.json",
                  {name: {"bytes": (folder / name).stat().st_size, "sha256": file_digest(folder / name)}
                   for name in (*sorted(CONTROL_FILES), *files) if (folder / name).is_file()})


def production(stage):
    """Production entry has no caller-selected inputs other than the exact stage."""
    require(PRODUCTION_ENABLED and DIRECTOR_CERT_SHA256, "B1 production activation is blocked")
    require(stage in SUFFIX, "unknown stage")
    require_canonical_workspace(__file__)
    folder = exact_path(ROOT / "tmp/p05-b1-qualification" / f"stage-{stage}")
    with workspace_writer_lock(folder.parent):
        signed = read_control(folder / "director.json")
        signature = read_control(folder / "director.p7s")
        verify_cms(signed, signature, DIRECTOR_CERT_SHA256, ROOT / VERIFIER)
        principal = windows_principal()
        order = validate_order(signed, stage, principal)
        records = {name: read_control(folder / name) for name in sorted(RECORD_FILES)}
        require_records(order, records, read_control(exact_path(ROOT / REGISTER)))
        require_unused(folder, order)
        plan = read_control(folder / "plan.json")
        argv, _ = validate_plan(plan, order)
        parse_canonical(plan, "production plan")
        preflight = read_control(folder / "preflight.json")
        require(sha(preflight) == order["preflightSha256"], "preflight differs from signed authority")
        env = production_environment(os.environ)
        command = native_command(argv)
        preflight_json = parse_canonical(preflight, "production preflight")
        installed, identities, sources = verify_integrity(order, preflight_json, command, env)

        def complete(start_ns, finish_ns):
            require_stage_log(folder)
            observed, source_ids, fresh_sources = artifact_inputs()
            require(observed == installed and source_ids == identities and fresh_sources == sources,
                    "source or tool identity changed during execution")
            require(inspect_git_configuration(ROOT) == preflight_json["gitConfigSha256"],
                    "Git config changed during qualification")
            require(tuple(git(ROOT, "rev-parse", "HEAD", "HEAD^{tree}").splitlines()) ==
                    (order["launchCommit"], order["launchTree"]), "launch identity changed during execution")
            expected_status = [] if stage != 3 else ["?? math/engine-numeric/gradle.lockfile"]
            require(git(ROOT, "status", "--porcelain=v1", "--untracked-files=all").splitlines() == expected_status,
                    "unexpected worktree changes during qualification")
            if stage in (4, 5):
                capture_classes(ROOT / CLASSES_PATH, sources, identities, installed, order, folder, start_ns, finish_ns)
            else:
                lock = ROOT / "math/engine-numeric/gradle.lockfile"
                require(blob_id(read_control(exact_path(lock))) == LOCK_BLOB, "unexpected seventh lockfile")

        controls = (("director.json", signed), ("director.p7s", signature), ("plan.json", plan),
                    ("preflight.json", preflight), *records.items())
        require_launch_state(folder, principal, controls, order, preflight_json, command, env)
        env.update(CALCULATOR_B1_PLAN=str(folder / "plan.json"), CALCULATOR_B1_PLAN_SHA256=order["planSha256"])
        return execute_once(folder, order, command, env, ROOT, complete)
