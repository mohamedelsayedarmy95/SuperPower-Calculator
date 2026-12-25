// Run under the installed Groovy 3.0.21. Compiles the observer helpers in memory.
// The Gradle script instance and its lifecycle callbacks are never executed.
import groovy.json.JsonOutput
import org.gradle.api.artifacts.verification.DependencyVerificationMode

import java.nio.file.Files
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

assert GroovySystem.version == '3.0.21'
File workspace = new File(args[0])
File fixture = new File(args[1])
File observer = new File(workspace, 'gradle/qualification/p05-b1-observer.init.gradle')
File cleanup = new File(workspace, 'gradle/no-cache-cleanup.init.gradle.kts')
def loader = new GroovyClassLoader(getClass().classLoader)
loader.parseClass(observer)
def policy = loader.loadClass('B1ObserverPolicy')
int cases = 0
def test = { String name, Closure action ->
    action()
    cases++
    println('PASS ' + name)
}
def reject = { String fragment, Closure action ->
    try {
        action()
        throw new AssertionError((Object)('expected failure: ' + fragment))
    } catch (org.gradle.api.GradleException failure) {
        assert failure.message.contains(fragment): failure.message
    }
}
def hash = { byte[] bytes -> MessageDigest.getInstance('SHA-256').digest(bytes).encodeHex().toString() }
[0L, 1L, 1024L, 262144L, 262145L, Long.MAX_VALUE].each { long size ->
    test('bounded long size ' + size) {
        if (size == 0L || size > 262144L) reject('plan size') { policy.requirePlanSize(size) }
        else policy.requirePlanSize(size)
    }
}

def expected = [':math:engine-numeric:compileKotlin', ':math:engine-numeric:compileTestKotlin']
def plan = [schema: 1, stage: 4, workspace: policy.WORKSPACE, executor: 'DOMAIN\\fixture',
    launchCommit: '1'*40, launchTree: '2'*40, wrapperSha256: '3'*64, environmentSha256: '4'*64,
    guardSha256: '5'*64, observerSha256: hash(observer.bytes), preflightSha256: '6'*64,
    receipt: 'tmp/p05-b1-qualification/stage-4/invocation.receipt',
    arguments: ['--offline', '-Djava.io.tmpdir=D:\\Job\\calculator\\tmp\\os-tmp'], taskGraph: expected]
def planPath = new File(fixture, 'plan.json').toPath()
def readRaw = { String json ->
    byte[] bytes = json.getBytes(StandardCharsets.UTF_8)
    Files.write(planPath, bytes)
    policy.readPlan(planPath, hash(bytes))
}
def read = { Map value -> readRaw(JsonOutput.toJson(new TreeMap(value))) }
test('canonical plan and distinct graph') {
    assert read(plan).taskGraph == expected
    policy.verifyGraph(policy.taskSet(expected), expected.reverse())
}
test('actual bounded file reader rejects oversized plan') {
    reject('plan size') { readRaw(' ' * 262145) }
}
test('invalid plan shape and schema') {
    reject('schema fields') { readRaw('[]') }
    reject('schema or stage') { read(plan + [schema: 2]) }
    reject('schema fields') { read(plan + [extra: true]) }
    String normal = JsonOutput.toJson(new TreeMap(plan))
    reject('duplicate key') { readRaw(normal[0..-2] + ',"schema":1}') }
}
test('wrong workspace and plan digest') {
    reject('workspace') { read(plan + [workspace: 'D:\\Other']) }
    read(plan)
    reject('digest differs') { policy.readPlan(planPath, '0'*64) }
}
test('missing, extra, duplicate and processor tasks') {
    Set tasks = policy.taskSet(expected)
    reject('graph differs') { policy.verifyGraph(tasks, expected[0..0]) }
    reject('graph differs') { policy.verifyGraph(tasks, expected + ':app:lintDebug') }
    reject('duplicate') { policy.verifyGraph(tasks, expected + expected[0]) }
    reject('annotation processing') { policy.verifyGraph(tasks, expected + ':app:kaptDebug') }
    reject('annotation processing') { policy.verifyGraph(tasks, expected + ':app:kspDebug') }
}
def approved = [cleanup.toPath(), observer.toPath()]
def sp = [initScripts: [cleanup, observer], allInitScripts: [cleanup, observer],
          offline: true, buildCacheEnabled: false, configurationCacheRequested: false,
          dependencyVerificationMode: DependencyVerificationMode.STRICT, writeDependencyVerifications: []]
test('strict settings and exact scripts') { policy.verifyControls(sp, plan, approved) }
test('incorrect strict verification and cache settings') {
    reject('strict dependency') {
        policy.verifyControls(sp + [dependencyVerificationMode: DependencyVerificationMode.LENIENT], plan, approved)
    }
    reject('strict dependency') {
        policy.verifyControls(sp + [writeDependencyVerifications: ['sha256']], plan, approved)
    }
    reject('offline/cache') { policy.verifyControls(sp + [configurationCacheRequested: true], plan, approved) }
}
test('incorrect explicit and effective script order') {
    reject('explicit init') { policy.verifyControls(sp + [initScripts: [observer, cleanup]], plan, approved) }
    reject('effective init') { policy.verifyControls(sp + [allInitScripts: [cleanup, observer, cleanup]], plan, approved) }
}
test('incorrect observer and cleanup digests') {
    reject('digest differs') { policy.verifyControls(sp, plan + [observerSha256: '0'*64], approved) }
    File wrong = new File(fixture, 'wrong-cleanup.init.gradle.kts')
    wrong.text = '// fixture only'
    def withWrong = sp + [initScripts: [wrong, observer], allInitScripts: [wrong, observer]]
    reject('digest differs') { policy.verifyControls(withWrong, plan, [wrong.toPath(), observer.toPath()]) }
}
test('wrong settings canonical root') {
    reject('settings workspace differs') { policy.verifySettings(sp, fixture.toPath(), plan, approved) }
}
println('OBSERVER_HOST_PASS ' + cases + ' cases; pinned Groovy ' + GroovySystem.version)
