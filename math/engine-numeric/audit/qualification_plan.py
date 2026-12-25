"""Source-only exact argument-vector contract for the future B1 guard.

No subprocess, Gradle, shell, filesystem mutation or authorization action.
The actual local guard must independently be reviewed and consume only the
validated vector, enforce the graph and exclusively create a receipt.
"""
import hashlib
import json
import re

CLEANUP = "gradle/no-cache-cleanup.init.gradle.kts"
OBSERVER = "gradle/qualification/p05-b1-observer.init.gradle"


PREFIX = (
    "--offline", "--no-daemon", "--no-build-cache", "--no-configuration-cache",
    "--dependency-verification=strict", "--console=plain", "--info",
    "-I", CLEANUP,
    "-I", OBSERVER,
    "-Dorg.gradle.caching=false", "-Dorg.gradle.configuration-cache=false",
    r"-Djava.io.tmpdir=D:\Job\calculator\tmp\os-tmp", "-Pkotlin.incremental=false",
)
SUFFIX = {
    3: ("--write-locks", ":math:engine-numeric:dependencies"),
    4: ("-Pkotlin.compiler.execution.strategy=in-process", "--rerun-tasks",
        ":math:engine-numeric:compileKotlin", ":math:engine-numeric:compileTestKotlin"),
    5: ("-Pkotlin.compiler.execution.strategy=in-process", "--rerun-tasks", "--continue",
        ":math:contracts:test", ":math:parser:test", ":math:engine-exact:test",
        ":math:engine-numeric:test", ":core:designsystem:testDebugUnitTest",
        ":core:designsystem:testReleaseUnitTest", ":app:testDebugUnitTest",
        ":app:testReleaseUnitTest", ":app:lintDebug", ":app:lintRelease"),
}
WORKSPACE = r"D:\Job\calculator"
TASK = re.compile(r":[A-Za-z0-9_.-]+(?::[A-Za-z0-9_.-]+)*\Z")
HEX40 = re.compile(r"[0-9a-f]{40}\Z")
HEX64 = re.compile(r"[0-9a-f]{64}\Z")


def require(condition, message):
    if not condition:
        raise ValueError(message)


def unique_pairs(pairs):
    value = {}
    for key, item in pairs:
        require(key not in value, "duplicate plan key")
        value[key] = item
    return value


def validate_plan(raw, authority):
    """Return the immutable exact argv and task set; trust only reviewed authority.

    The caller verifies the Director's authority, local path and all actual
    identities/hashes independently, then compares them with this contract.
    No function here creates or consumes an execution authorization.
    """
    require(len(raw) <= 262144, "plan too large")
    require(hashlib.sha256(raw).hexdigest() == authority["planSha256"], "plan digest differs")
    plan = json.loads(raw.decode("utf-8"), object_pairs_hook=unique_pairs)
    require(set(plan) == {"schema", "stage", "executor", "launchCommit", "launchTree",
                         "workspace", "wrapperSha256", "environmentSha256",
                         "guardSha256", "observerSha256", "preflightSha256",
                         "receipt", "arguments", "taskGraph"}, "unknown or missing plan key")
    stage = plan["stage"]
    require(type(stage) is int and stage in SUFFIX and type(plan["schema"]) is int and plan["schema"] == 1, "invalid stage/schema")
    require(plan["workspace"] == WORKSPACE, "wrong workspace")
    for key in ("stage", "executor", "launchCommit", "launchTree", "wrapperSha256",
                "environmentSha256", "guardSha256", "observerSha256", "preflightSha256", "receipt"):
        require(plan[key] == authority[key], f"authority mismatch: {key}")
    require(isinstance(plan["executor"], str) and bool(plan["executor"].strip()), "missing executor")
    for key in ("launchCommit", "launchTree"):
        require(isinstance(plan[key], str) and HEX40.fullmatch(plan[key]), f"invalid {key}")
    for key in ("wrapperSha256", "environmentSha256", "guardSha256", "observerSha256", "preflightSha256"):
        require(isinstance(plan[key], str) and HEX64.fullmatch(plan[key]), f"invalid {key}")
    require(plan["receipt"] == f"tmp/p05-b1-qualification/stage-{stage}/invocation.receipt",
            "receipt path differs from stage")
    require(isinstance(plan["arguments"], list) and tuple(plan["arguments"]) == PREFIX + SUFFIX[stage],
            "argument vector differs from exact stage contract")
    graph = plan["taskGraph"]
    approved = task_set(graph)
    entry = {x for x in SUFFIX[stage] if x.startswith(":")}
    require(entry <= approved, "missing entry task")
    return tuple(plan["arguments"]), approved


def task_set(graph):
    require(isinstance(graph, list) and 0 < len(graph) <= 1000, "invalid task graph")
    require(all(isinstance(task, str) and TASK.fullmatch(task) for task in graph), "invalid task path")
    result = frozenset(graph)
    require(len(graph) == len(result), "duplicate graph task")
    require(all("kapt" not in task.lower() and "ksp" not in task.lower() for task in graph),
            "annotation processing task forbidden")
    return result


def validate_graph(expected, observed):
    require(task_set(observed) == expected, "actual task graph differs from sealed plan")
