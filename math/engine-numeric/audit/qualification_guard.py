"""B1 host qualification guard. This revision can start only its echo probe."""

import hashlib
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import sys
from datetime import datetime, timezone

# PowerShell starts this worker with Python isolated mode. Import the adjacent,
# reviewed contract instead of resolving it through the caller's environment.
sys.path.insert(0, str(Path(__file__).resolve().parent))
from qualification_plan import (CLEANUP, OBSERVER, SUFFIX, WORKSPACE, require,
                                unique_pairs, validate_plan)

GIT = Path(r"C:\Program Files\Git\cmd\git.exe")
GUARD = "gradle/qualification/p05-b1-guard.ps1"
WORKER = "math/engine-numeric/audit/qualification_guard.py"
CONTRACT = "math/engine-numeric/audit/qualification_plan.py"
WRAPPER = "gradlew.bat"
WRAPPER_SETTINGS = "gradle/wrapper/gradle-wrapper.properties"
WRAPPER_JAR = "gradle/wrapper/gradle-wrapper.jar"
CACHE_ENTRY = "wrapper/dists/gradle-8.9-bin/90cnw93cvbtalezasaz0blq0a"
DISTRIBUTION = "gradle-8.9"
WRAPPER_SETTINGS_SHA256 = "dc0c4f45f299ac2d51077dd1587e619128d091816ad9170d535a23694ddf355b"
MOCK_EXECUTOR = "B1_HOST_SUBSTITUTE"
PROBE_FLAGS = ("-I", "-S", "-B")
ENV_KEYS = ("SYSTEMROOT", "SYSTEMDRIVE", "WINDIR", "COMSPEC", "PATH",
            "JAVA_HOME", "ANDROID_HOME", "ANDROID_SDK_ROOT", "USERPROFILE",
            "LOCALAPPDATA", "PROGRAMDATA")
# Ignored paths that Gradle itself writes, one build folder per module. Their
# bytes are bound into the measured inputs; nothing here deletes them.
BUILD_STATE_ROOTS = (".gradle", ".kotlin", "build", "app/build", "core/designsystem/build",
                     "math/contracts/build", "math/parser/build", "math/engine-exact/build",
                     "math/engine-numeric/build")
# Ignored data that no build step reads. Any other ignored file stops the run.
INERT_IGNORED_ROOTS = ("tmp", ".idea")
# Fixed rather than inherited: Windows PowerShell appends .CPL, so an inherited
# value would tie the signed environment identity to the launching shell.
PATHEXT = ".COM;.EXE;.BAT;.CMD"
BLOCKED_OPTIONS = frozenset(("JAVA_OPTS", "GRADLE_OPTS", "JAVA_TOOL_OPTIONS", "JDK_JAVA_OPTIONS",
                             "_JAVA_OPTIONS", "GRADLE_HOME", "CLASSPATH", "JAVA_OPTIONS"))


def encoded(data):
    return json.dumps(data, sort_keys=True, separators=(",", ":"), allow_nan=False).encode("utf-8")


def sha(data):
    return hashlib.sha256(data).hexdigest()


def safe_path(path):
    require(path.is_absolute() and ".." not in path.parts, "noncanonical path")
    for item in (*reversed(path.parents), path):
        info = item.lstat()
        require(not stat.S_ISLNK(info.st_mode) and
                not getattr(info, "st_file_attributes", 0) & stat.FILE_ATTRIBUTE_REPARSE_POINT,
                "unsafe reparse path")
    require(path.resolve(strict=True) == path, "path substitution")
    return path


def file_digest(path):
    require(safe_path(path).is_file(), f"expected regular file: {path.name}")
    with path.open("rb") as source:
        return hashlib.file_digest(source, "sha256").hexdigest()


def read_control(path):
    require(safe_path(path).is_file(), "expected a control file")
    with path.open("rb") as handle:
        raw = handle.read(262145)
    require(0 < len(raw) <= 262144, "invalid control file size")
    return raw


def refuse_number(literal):
    raise ValueError(f"control numbers must be whole numbers: {literal}")


def parse_object(raw):
    # No control field is fractional, and 1.0 must never stand in for 1.
    data = json.loads(raw, object_pairs_hook=unique_pairs, parse_float=refuse_number,
                      parse_constant=refuse_number)
    require(isinstance(data, dict), "control input must be a JSON object")
    return data


def parse_canonical(raw, name):
    """Accept only the single byte form `encoded` writes. Untrusted bytes are never rewritten."""
    data = parse_object(raw)
    require(raw == encoded(data), f"{name} must be canonical JSON")
    return data


def git(workspace, *args):
    environment = {k: v for k, v in os.environ.items() if not k.upper().startswith("GIT_")}
    environment.update(GIT_CONFIG_NOSYSTEM="1", GIT_CONFIG_GLOBAL=os.devnull, GIT_ATTR_NOSYSTEM="1")
    command = [str(safe_path(GIT)), "--no-optional-locks", "--no-replace-objects",
               "-c", "core.fsmonitor=false", "-c", f"core.attributesFile={os.devnull}",
               "-c", f"core.excludesFile={os.devnull}", "-C", str(workspace), *args]
    completed = subprocess.run(command, env=environment, capture_output=True, timeout=12, check=False)
    require(completed.returncode == 0, f"Git preflight failed: {args[0]}")
    return completed.stdout.decode("utf-8", errors="strict")


def windows_relative(name):
    # Git may admit names Windows aliases or NTFS alternate streams would reinterpret.
    components = name.split("/")
    require(all(piece not in ("", ".", "..") and not os.path.isreserved(piece)
                and not re.search(r'[\\:\x00]|[. ]$', piece)
                for piece in components), "unsafe Git path")
    return Path(*components)


def ensure_no_implicit_init(home):
    for name in ("init.gradle", "init.gradle.kts"):
        require(not os.path.lexists(home / name), "unauthorized Gradle init input")
    folder = home / "init.d"
    if os.path.lexists(folder):
        require(safe_path(folder).is_dir(), "invalid init.d path")
        for entry in folder.iterdir():
            safe_path(entry)
            require(not entry.name.lower().endswith((".gradle", ".gradle.kts")),
                    "unauthorized Gradle init input")


def distribution_inventory(workspace, home):
    # An offline flag does not stop wrapper bootstrap. Verify the actual cached
    # distribution against the separately bound extracted-file inventory.
    require(file_digest(workspace / WRAPPER_SETTINGS) == WRAPPER_SETTINGS_SHA256,
            "wrapper distribution identity differs")
    entry = home / CACHE_ENTRY
    distribution = safe_path(entry / DISTRIBUTION)
    require(safe_path(entry / "gradle-8.9-bin.zip.ok").is_file(), "offline wrapper cache marker missing")
    require(safe_path(distribution / "lib/gradle-launcher-8.9.jar").is_file(),
            "cached launcher missing")
    ensure_no_implicit_init(distribution)
    files = {}
    for folder, dirs, names in os.walk(distribution, followlinks=False):
        parent = Path(folder)
        for name in dirs:
            safe_path(parent / name)
        for name in names:
            child = parent / name
            files[child.relative_to(distribution).as_posix()] = file_digest(child)
    return files


def distribution_digest(workspace, home):
    return sha(encoded(distribution_inventory(workspace, home)))


def under(name, roots):
    return any(name.startswith(root + "/") for root in roots)


def is_build_configuration(name):
    name = name.lower()
    return (name.endswith((".gradle", ".gradle.kts", "/gradle.properties", "/local.properties"))
            or name == "gradle.properties" or name.startswith(("buildsrc/", "build-logic/", "gradle/")))


def workspace_state(workspace):
    """Digest of what a clean `git status` does not compare with the commit.

    Status says nothing about ignored files or index-flagged entries, so both
    are checked here, whichever ignore rule hid a file.
    """
    entries = git(workspace, "ls-files", "-z", "-v").split("\0")[:-1]
    require(all(entry.startswith("H ") for entry in entries), "tracked file hidden by an index flag")
    state = {}
    ignored = git(workspace, "ls-files", "-z", "--others", "--ignored", "--exclude-standard")
    for name in ignored.split("\0")[:-1]:
        if under(name, INERT_IGNORED_ROOTS) or name == "local.properties":
            continue  # local.properties has its own content rule and digest
        require(under(name, BUILD_STATE_ROOTS) and not is_build_configuration(name),
                f"concealed input (unauthorized ignored build configuration or file): {name}")
        state[name] = file_digest(workspace / windows_relative(name))
    exclude = workspace / git(workspace, "rev-parse", "--git-path", "info/exclude").strip()
    state[".git/info/exclude"] = file_digest(exclude) if os.path.lexists(exclude) else None
    return sha(encoded(state))


def snapshot(workspace, home):
    safe_path(workspace)
    safe_path(home)
    require(not git(workspace, "status", "--porcelain=v1", "--untracked-files=all"),
            "dirty tracked or untracked workspace")
    commit, tree = git(workspace, "rev-parse", "HEAD", "HEAD^{tree}").splitlines()
    names = git(workspace, "ls-files", "-z").split("\0")[:-1]
    require(len(names) == len({name.casefold() for name in names}), "case-aliased tracked paths")
    inputs = {name: file_digest(workspace / windows_relative(name)) for name in names}
    require({GUARD, WORKER, CONTRACT, OBSERVER, CLEANUP, WRAPPER, WRAPPER_SETTINGS,
             WRAPPER_JAR} <= inputs.keys(),
            "mandatory tracked input missing")
    inputs["workspaceState"] = workspace_state(workspace)
    ensure_no_implicit_init(home)
    for label, path in (("projectLocalProperties", workspace / "local.properties"),
                        ("userGradleProperties", home / "gradle.properties")):
        inputs[label] = file_digest(path) if os.path.lexists(path) else None
    inputs["distribution"] = distribution_digest(workspace, home)
    inputs["git"] = file_digest(GIT)
    inputs["python"] = file_digest(Path(sys.executable))
    return commit, tree, inputs


def child_environment(home, temp, inherited):
    inherited = {key.upper(): value for key, value in inherited.items()}
    require(not any(key in BLOCKED_OPTIONS
                    or key.startswith(("ORG_GRADLE_PROJECT_", "CALCULATOR_B1_"))
                    for key in inherited), "unauthorized option or project environment")
    result = {key: inherited[key] for key in ENV_KEYS if key in inherited}
    result.update(GRADLE_USER_HOME=str(home), TEMP=str(temp), TMP=str(temp), PATHEXT=PATHEXT)
    return result


def now():
    return datetime.now(timezone.utc).isoformat()


def save_json(path, payload):
    with path.open("xb") as out:
        out.write(encoded(payload) + b"\n")
        out.flush()
        os.fsync(out.fileno())


def run_once(stage_folder, command, environment, workspace, evidence):
    """Exclusive use precedes spawn. All results after that point consume the receipt."""
    safe_path(stage_folder)
    receipt = stage_folder / "mock-invocation.receipt"
    started = now()
    try:
        handle = receipt.open("xb")
    except FileExistsError as error:
        raise ValueError("mock receipt already consumed") from error
    outcome = {"start": started, "exitCode": None, "mode": "SUBSTITUTE"}
    log = stage_folder / "substitute.log"
    try:
        with handle:
            handle.write(encoded({**evidence, "start": started, "mode": "SUBSTITUTE"}) + b"\n")
            handle.flush()
            os.fsync(handle.fileno())
        with log.open("xb") as out:
            completed = subprocess.run(command, env=environment, cwd=workspace, stdout=out,
                                       stderr=subprocess.STDOUT, timeout=20, check=False)
        outcome["exitCode"] = completed.returncode
        return completed.returncode
    except (OSError, subprocess.SubprocessError) as error:
        outcome["error"] = type(error).__name__
        raise
    finally:
        outcome["finish"] = now()
        if log.is_file():
            outcome["logSha256"] = file_digest(log)
        save_json(stage_folder / "substitute-outcome.json", outcome)


def substitute(stage, fixture, inherited=None):
    require(stage in SUFFIX, "invalid substitute stage")
    fixture = safe_path(fixture)
    test_root = safe_path(Path(WORKSPACE) / "tmp")
    require(fixture.parent == test_root and re.fullmatch(r"b1-host-fixture-[a-z0-9_]+", fixture.name),
            "substitute requires its isolated mock fixture directory")
    workspace = safe_path(fixture / "project")
    home = safe_path(fixture / "gradle-home")
    temp = safe_path(fixture / "scratch")
    folder = safe_path(fixture / f"stage-{stage}")
    authority = parse_object(read_control(folder / "mock-authority.json"))
    require(authority.get("mode") == "MOCK_ONLY" and authority.get("stage") == stage
            and authority.get("executor") == MOCK_EXECUTOR, "wrong mock stage, executor or authority")
    require(authority.get("fixture") == str(fixture), "wrong mock fixture")
    raw = read_control(folder / "plan.json")
    argv, _ = validate_plan(raw, authority)
    preflight_raw = read_control(folder / "preflight.json")
    require(sha(preflight_raw) == authority["preflightSha256"], "preflight digest differs")
    preflight = parse_object(preflight_raw)
    commit, tree, inputs = snapshot(workspace, home)
    require((commit, tree) == (authority["launchCommit"], authority["launchTree"]),
            "actual launch identity differs")
    require(inputs[WRAPPER] == authority["wrapperSha256"], "actual wrapper identity differs")
    require(inputs[OBSERVER] == authority["observerSha256"], "actual observer identity differs")
    require(inputs[GUARD] == authority["guardSha256"], "actual guard identity differs")
    candidate = Path(__file__).absolute().parents[3]
    require(all(inputs[name] == file_digest(candidate / name) for name in (GUARD, WORKER, CONTRACT)),
            "invoked harness and fixture harness differ")
    require(preflight == {"status": "PASS", "launchCommit": commit, "launchTree": tree,
                          "inputSha256": sha(encoded(inputs))}, "bound preflight inputs differ")
    env = child_environment(home, temp, os.environ if inherited is None else inherited)
    require(sha(encoded(env)) == authority["environmentSha256"], "approved environment differs")
    env.update(CALCULATOR_B1_PLAN=str(folder / "plan.json"),
               CALCULATOR_B1_PLAN_SHA256=authority["planSha256"])
    require(sha(read_control(folder / "plan.json")) == authority["planSha256"],
            "plan changed after preflight")
    # The diagnostic behavior is available only within the mock authority.
    behavior = authority.get("probe")
    require(behavior in ("pass", "partial-failure"), "invalid substitute behavior")
    command = [str(safe_path(Path(sys.executable))), *PROBE_FLAGS, str(safe_path(Path(__file__))),
               "--substitute-probe", behavior, *argv]
    return run_once(folder, command, env, workspace, {"stage": stage, "launchCommit": commit,
                    "launchTree": tree, "planSha256": authority["planSha256"]})


def main(args):
    if args and args[0] == "--substitute-probe":
        if len(args) < 2 or args[1] not in ("pass", "partial-failure"):
            return 2
        print(json.dumps(args[2:]), flush=True)
        if args[1] == "partial-failure":
            print("substitute partial output", flush=True)
            print("substitute stderr output", file=sys.stderr, flush=True)
            return 7
        return 0
    try:
        if len(args) == 3 and args[0] == "--substitute":
            return substitute(int(args[1]), Path(args[2]))
        if len(args) == 2 and args[0] == "--production":
            from production_qualification import production
            return production(int(args[1]))
        raise ValueError("B1 production activation is blocked or invocation is invalid")
    except (OSError, ValueError, KeyError, subprocess.SubprocessError) as error:
        print(f"B1 guard: {error}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
