package net.akehurst.omg.uml.v2_5_1.demo

import net.akehurst.omg.uml.v2_5_1.diagrams.UmlCommunicationRules
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlToDiagram
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class test_UmlCommunicationRules {

    @Test
    fun communication_diagram() {
        val read = DemoDiagrams.read(DemoDiagrams.communicationDiagram)
        val res = UmlToDiagram(read.reader.factory).transform(UmlCommunicationRules.transform, listOf(read.element), read.idOf)
        println("m2m issues: ${res.issues}")
        assertTrue(res.issues.errors.isEmpty(), res.issues.toString())
        assertEquals(1, res.diagrams.size)
        val d = res.diagrams[0]
        d.edge.forEach { println("  edge '${it.id}' ${it.sourceId}->${it.targetId} '${it.label.replace("\n", " | ")}'") }
        assertEquals(listOf("customer : Customer", "shop : Shop", "payment : PaymentService"), d.node.map { it.label })
        assertEquals(
            setOf(
                Triple("customer", "shop", "1: addItem\n2: placeOrder"),
                Triple("shop", "shop", "3: checkStock"),
                Triple("shop", "payment", "4: pay"),
                Triple("payment", "shop", "5: paid"),
                Triple("shop", "customer", "6: outOfStock\n7: confirm"),
            ),
            d.edge.map { Triple(it.sourceId, it.targetId, it.label) }.toSet()
        )
    }
}
