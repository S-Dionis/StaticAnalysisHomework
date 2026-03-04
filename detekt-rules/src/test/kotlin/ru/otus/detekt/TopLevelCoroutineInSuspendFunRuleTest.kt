package ru.otus.detekt

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.rules.KotlinCoreEnvironmentTest
import io.gitlab.arturbosch.detekt.test.compileAndLintWithContext
import io.kotest.matchers.collections.shouldHaveSize
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.junit.jupiter.api.Test

@KotlinCoreEnvironmentTest
internal class TopLevelCoroutineInSuspendFunRuleTest(private val env: KotlinCoreEnvironment) {

    private val rule = TopLevelCoroutineInSuspendFunRule(Config.empty)

    @Test
    fun `reports async in suspend functions`() {

        val code = """
            import kotlinx.coroutines.CoroutineScope
            import kotlinx.coroutines.launch
            import kotlin.coroutines.CoroutineContext
            import kotlin.coroutines.EmptyCoroutineContext

            class MyScope : CoroutineScope {
                override val coroutineContext: CoroutineContext = EmptyCoroutineContext
            }

            suspend fun load(scope: MyScope) {
                scope.launch { }
            }
        """.trimIndent()

        val findings = rule.compileAndLintWithContext(env, code)
        findings shouldHaveSize 1
    }

    @Test
    fun `does not report launch inside coroutineScope builder`() {
        val code = """
            import kotlinx.coroutines.coroutineScope
            import kotlinx.coroutines.launch

            suspend fun load() {
                coroutineScope {
                    launch { }
                }
            }
        """.trimIndent()

        val findings = rule.compileAndLintWithContext(env, code)
        findings shouldHaveSize 0
    }

    @Test
    fun `does not report async inside supervisorScope builder`() {
        val code = """
            import kotlinx.coroutines.async
            import kotlinx.coroutines.supervisorScope

            suspend fun load() {
                supervisorScope {
                    async { 1 }
                }
            }
        """.trimIndent()

        val findings = rule.compileAndLintWithContext(env, code)
        findings shouldHaveSize 0
    }
}
