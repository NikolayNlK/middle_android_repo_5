package com.yandex.practicum.middle_homework_5.gradle_plugins.`find-untranslated-plugin`

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.*
import javax.xml.parsers.DocumentBuilderFactory

class FindUntranslatedStringsPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        project.tasks.register("untranslatedStrings", FindUntranslatedStringsTask::class.java)
    }
}

abstract class FindUntranslatedStringsTask : DefaultTask() {
    @TaskAction
    fun findUntranslatedStrings() {
        val resDir = File(project.projectDir, "src/main/res")
        val stringResourceMap = resDir.listStringResFiles().associateWith { it.extractStringResourceIdentifiers() }
        val stringResourceNames = stringResourceMap.values.flatMapTo(HashSet()) { it }

        val error = StringBuilder()

        for (entry in stringResourceMap.entries) {
            if (entry.value.containsAll(stringResourceNames))
                continue

            error.append("\nin \"")
            error.append(entry.key.absolutePath)
            error.append("\":\n")
            for (missing in stringResourceNames.toMutableSet().apply { removeAll(entry.value)}) {
                error.append("  - ")
                error.append(missing)
                error.append('\n')
            }
        }

        if (error.isNotEmpty()) {
            error.insert(0, "The following string resources have no translation:\n")
            throw GradleException(error.toString().trim())
        }
    }

    fun File.listStringResFiles(): List<File> =
        if (isDirectory)
            listFiles().flatMap { it.listStringResFiles() }
        else if (name == "strings.xml") listOf(this)
        else Collections.emptyList()

    fun File.extractStringResourceIdentifiers(): Set<String> =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(this)
            .getElementsByTagName("string")
            .let { nodeList ->
                (0 until nodeList.length).mapTo(HashSet()) { i ->
                    val node = nodeList.item(i) // node - один узел из списка stringsFromXml.
                    val name = node.attributes?.getNamedItem("name")?.nodeValue
                        ?: "" // получаем атрибуты узла (в данном случае name).
                    name // возвращаем значения атрибута name.
                }
            }
}
