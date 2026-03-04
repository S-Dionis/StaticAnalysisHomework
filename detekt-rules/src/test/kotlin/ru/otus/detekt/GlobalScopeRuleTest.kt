package ru.otus.detekt

import io.gitlab.arturbosch.detekt.api.Config
import io.gitlab.arturbosch.detekt.rules.KotlinCoreEnvironmentTest
import io.gitlab.arturbosch.detekt.test.compileAndLintWithContext
import io.kotest.matchers.collections.shouldHaveSize
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment
import org.junit.jupiter.api.Test


@KotlinCoreEnvironmentTest
internal class  GlobalScopeRuleTest(private val env: KotlinCoreEnvironment)  {
    private val rule = GlobalScopeRule(Config.empty)

    @Test
    fun `reports launch in global scope`() {

        val code = """
            import kotlinx.coroutines.Dispatchers
            import kotlinx.coroutines.GlobalScope
            import kotlinx.coroutines.launch
    
            fun test() {
                GlobalScope.launch(Dispatchers.IO) {
                    println("Work finished")
                }
            }
        """.trimIndent()

        val findings = rule.compileAndLintWithContext(env, code)
        findings shouldHaveSize 1
    }

    @Test
    fun `reports async in global scope`() {

        val code = """
            import kotlinx.coroutines.Dispatchers
            import kotlinx.coroutines.GlobalScope
            import kotlinx.coroutines.async

            fun test() {
                GlobalScope.async(Dispatchers.IO) {
                    "Work finished"
                }
            }
        """.trimIndent()

        val findings = rule.compileAndLintWithContext(env, code)
        findings shouldHaveSize 1
    }



}
