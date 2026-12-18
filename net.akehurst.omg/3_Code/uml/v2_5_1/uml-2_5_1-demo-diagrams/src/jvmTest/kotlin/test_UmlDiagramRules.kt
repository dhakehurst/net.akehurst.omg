package net.akehurst.omg.uml.v2_5_1.demo


import net.akehurst.omg.uml.v2_5_1.diagrams.UmlToDiagram
import net.akehurst.omg.uml.v2_5_1.diagrams.UmlDiagramRules
import net.akehurst.omg.uml.v2_5_1.diagrams.isActivityFrame

import net.akehurst.omg.diagram.Diagram
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith

class test_UmlDiagramRules {

    private fun Diagram.dump() = buildString {
        appendLine("$name ($kind)")
        allNode.forEach { n -> appendLine("  node '${n.id}' ${n.shape} '${n.label}' kw=${n.keyword} opt=${n.option} comps=${n.compartment.filter { it.item.isNotEmpty() }.map { it.name + it.item }} children=${n.child.map { it.id }} ports=${n.port.map { it.id }}") }
        edge.forEach { e -> appendLine("  edge ${e.shape} ${e.sourceId}->${e.targetId} '${e.label}' kw=${e.keyword} opt=${e.option} ends=${e.sourceEnd.decoration}${e.sourceEnd.label}/${e.targetEnd.decoration}${e.targetEnd.label}") }
    }

    private fun run(example: DemoDiagrams.Example): Diagram {
        val read = DemoDiagrams.read(example)
        println("--- ${example.title}: XMI issues ${read.issues}")
        val res = UmlToDiagram(read.reader.factory).transform(UmlDiagramRules.transform, listOf(read.element), read.idOf)
        println("m2m issues: ${res.issues}")
        res.diagrams.forEach { println(it.dump()) }
        assertEquals(1, res.diagrams.size)
        val d = res.diagrams[0]
        val ids = (d.allNode.map { it.id } + d.edge.map { it.id }).toSet()
        d.edge.forEach { e -> assertTrue(e.sourceId in ids && e.targetId in ids, "edge ends not in diagram: ${e.id}") }
        return d
    }

    @Test
    fun class_diagram() {
        val d = run(DemoDiagrams.classDiagram)
        assertEquals(setOf("Vehicle", "Car", "Bicycle", "Engine", "Person", "Colour", "Drivable"), d.node.map { it.id }.toSet())
        assertEquals(listOf("Association", "Association", "Generalization", "Generalization", "InterfaceRealization"), d.edge.map { it.shape }.sorted())
    }

    @Test
    fun package_diagram() {
        val d = run(DemoDiagrams.packageDiagram)
        assertEquals("pkg ${d.name}", d.frameHeading)
        assertEquals("", d.frameNodeId)
        assertEquals(setOf("Catalog", "Orders", "Payments", "Offers"), d.node.map { it.label }.toSet())
        assertEquals(listOf("Dependency", "PackageImport", "PackageImport", "PackageMerge"), d.edge.map { it.shape }.sorted())
    }

    @Test
    fun object_diagram() {
        val d = run(DemoDiagrams.objectDiagram)
        assertEquals(setOf("myCar", "bob"), d.node.map { it.id }.toSet())
        assertEquals(listOf("Link"), d.edge.map { it.shape })
    }

    @Test
    fun component_diagram() {
        val d = run(DemoDiagrams.componentDiagram)
        assertEquals(5, d.node.size)
        assertEquals(listOf("InterfaceRealization", "InterfaceRealization", "Usage", "Usage"), d.edge.map { it.shape }.sorted())
    }

    @Test
    fun composite_structure_diagram() {
        val d = run(DemoDiagrams.compositeStructureDiagram)
        // the frame is the class: its port is drawn on the frame
        assertEquals("class Car", d.frameHeading)
        assertEquals("Car", d.frameNodeId)
        assertEquals(listOf("Car"), d.node.map { it.id })
        assertEquals(3, d.node[0].child.size)
        assertEquals(1, d.node[0].port.size)
        assertEquals(3, d.edge.size)
    }

    @Test
    fun deployment_diagram() {
        val d = run(DemoDiagrams.deploymentDiagram)
        assertEquals(setOf("AppServer", "DbServer", "shop.jar", "schema.sql"), d.node.map { it.id }.toSet())
        assertEquals(listOf("CommunicationPath", "Deployment", "Deployment"), d.edge.map { it.shape }.sorted())
    }

    @Test
    fun profile_diagram() {
        val d = run(DemoDiagrams.profileDiagram)
        assertEquals(setOf("Entity", "Service", "Class", "Component"), d.node.map { it.label }.toSet())
        assertEquals(listOf("Extension", "Extension"), d.edge.map { it.shape })
    }

    @Test
    fun activity_diagram() {
        val d = run(DemoDiagrams.activityDiagram)
        assertEquals("act ProcessOrder", d.frameHeading)
        assertEquals("ProcessOrder", d.frameNodeId)
        assertEquals(listOf("ProcessOrder"), d.node.map { it.id })
        assertEquals(2, d.node[0].child.size)
        // the activity parameter nodes are on the border (ports), not inside
        assertEquals(setOf("pOrder" to "ActivityParameterNode", "pParcel" to "ActivityParameterNode"), d.node[0].port.map { it.id to it.shape }.toSet())
        assertEquals(13, d.edge.size)
        val edges = d.edge.associateBy { it.id }
        assertEquals("pOrder" to "placeOrder.order", edges["o1"]!!.let { it.sourceId to it.targetId })
        assertEquals("ship.parcel" to "pParcel", edges["o2"]!!.let { it.sourceId to it.targetId })
    }

    @Test
    fun activity_diagram_with_activity_frame() {
        val d = run(DemoDiagrams.activityDiagram)
        assertFalse(d.isActivityFrame)
        assertEquals("act ProcessOrder", d.frameLabel)
        d.isActivityFrame = true
        assertTrue(d.isActivityFrame)
        assertTrue(d.frameRounded)
        // UMLDI: the activity's name without the diagram kind; the frame still stands for the activity
        assertEquals("ProcessOrder", d.frameLabel)
        assertEquals("act ProcessOrder", d.frameHeading)
        assertEquals("ProcessOrder", d.frameNodeId)
        d.isActivityFrame = false
        assertEquals("act ProcessOrder", d.frameLabel)
    }

    @Test
    fun isActivityFrame_only_for_activity_diagrams() {
        val d = run(DemoDiagrams.stateMachineDiagram)
        assertFailsWith<IllegalArgumentException> { d.isActivityFrame = true }
        assertFalse(d.frameRounded)
    }

    @Test
    fun use_case_diagram() {
        val d = run(DemoDiagrams.useCaseDiagram)
        assertEquals(setOf("Customer" to "Actor", "Bank" to "Actor", "ATM" to "Subject"), d.node.map { it.id to it.shape }.toSet())
        val atm = d.node.first { it.id == "ATM" }
        assertEquals(
            setOf("Withdraw" to "UseCase", "Balance" to "UseCase", "Authenticate" to "UseCase", "Receipt" to "UseCase", "Receipt.e.c" to "Comment"),
            atm.child.map { it.id to it.shape }.toSet()
        )
        // the extend's condition is a note anchored on the extend arrow (an edge ending on an edge)
        assertEquals("Condition: {receipt requested}\nextension point: receipt", atm.child.first { it.id == "Receipt.e.c" }.label)
        assertEquals(listOf("receipt"), atm.child.first { it.id == "Withdraw" }.compartment.first { it.name == "extension points" }.item)
        assertEquals(listOf("Annotation", "Association", "Association", "Association", "Extend", "Include", "Include"), d.edge.map { it.shape }.sorted())
        val edges = d.edge.associateBy { it.id }
        assertEquals("Withdraw" to "Authenticate", edges["Withdraw.i"]!!.let { it.sourceId to it.targetId })
        assertEquals("Receipt" to "Withdraw", edges["Receipt.e"]!!.let { it.sourceId to it.targetId })
        assertEquals("Receipt.e.c" to "Receipt.e", edges["Receipt.e.c.anchor"]!!.let { it.sourceId to it.targetId })
    }

    @Test
    fun state_machine_diagram() {
        val d = run(DemoDiagrams.stateMachineDiagram)
        assertEquals("stm Door", d.frameHeading)
        assertEquals("Door", d.frameNodeId)
        assertEquals(listOf("Door" to "StateMachine"), d.node.map { it.id to it.shape })
        val door = d.node[0]
        // the entry point is on the border of the state machine, so on the frame
        assertEquals(listOf("Door.service" to "EntryPoint"), door.port.map { it.id to it.shape })
        assertEquals(
            setOf("init" to "Initial", "Closed" to "State", "Opened" to "State", "Locked" to "State", "final" to "FinalState"),
            door.child.map { it.id to it.shape }.toSet()
        )
        val opened = door.child.first { it.id == "Opened" }
        assertEquals(setOf("Opened.init", "Ajar", "Wide"), opened.child.map { it.id }.toSet())
        assertEquals(listOf("Opened.stuck" to "ExitPoint"), opened.port.map { it.id to it.shape })
        val locked = door.child.first { it.id == "Locked" }
        assertEquals(listOf("entry / lightOn", "exit / lightOff", "tick / blink"), locked.compartment.first { it.name == "internal" }.item)
        // the internal transition t5 is not an edge
        assertEquals(setOf("t0", "t1", "t2", "t3", "t4", "t6", "t7", "t8", "t9", "t10", "t11"), d.edge.map { it.id }.toSet())
        assertTrue(d.edge.all { it.shape == "Transition" })
        val labels = d.edge.associate { it.id to it.label }
        assertEquals("lock [keyPresent] / engageBolt", labels["t3"])
        assertEquals("after 5 s", labels["t7"])
        assertEquals("", labels["t0"])
    }

    @Test
    fun interaction_overview_diagram() {
        val d = run(DemoDiagrams.interactionOverviewDiagram)
        assertEquals(listOf("Shopping"), d.node.map { it.id })
        val act = d.node[0]
        val uses = act.child.filter { it.shape == "InteractionUse" }
        assertEquals(setOf("io.browse" to "Browse", "io.checkout" to "Checkout", "io.cancel" to "Cancel"), uses.map { it.id to it.label }.toSet())
        assertEquals(7, d.edge.size)
    }

    @Test
    fun same_names_are_different_nodes() {
        // two classes named 'Item' in different packages, and a class 'Order' related to only one of them
        val example = DemoDiagrams.Example(
            "Same names", "shop", """${DemoDiagrams.HEAD}
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="shop" name="Shop">
      <packagedElement xmi:type="uml:Package" xmi:id="catalog" name="Catalog">
        <packagedElement xmi:type="uml:Class" xmi:id="catalog.Item" name="Item"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Package" xmi:id="orders" name="Orders">
        <packagedElement xmi:type="uml:Class" xmi:id="orders.Item" name="Item">
          <generalization xmi:type="uml:Generalization" xmi:id="orders.Item.g" general="catalog.Item"/>
        </packagedElement>
        <packagedElement xmi:type="uml:Class" xmi:id="orders.Order" name="Order">
          <generalization xmi:type="uml:Generalization" xmi:id="orders.Order.g" general="orders.Item"/>
        </packagedElement>
      </packagedElement>
    </packagedElement>
  </uml:Model>
${DemoDiagrams.TAIL}"""
        )
        val d = run(example)
        val items = d.allNode.filter { it.label == "Item" }
        assertEquals(setOf("catalog.Item", "orders.Item"), items.map { it.id }.toSet())
        val edges = d.edge.associate { it.id to (it.sourceId to it.targetId) }
        assertEquals("orders.Item" to "catalog.Item", edges["orders.Item.g"])
        assertEquals("orders.Order" to "orders.Item", edges["orders.Order.g"])
    }

    @Test
    fun class_diagram_showing_only_some_elements() {
        val read = DemoDiagrams.read(DemoDiagrams.classDiagram)
        val res = UmlToDiagram(read.reader.factory).transform(UmlDiagramRules.transform, listOf(read.element), read.idOf, showOnly = setOf("Car", "Engine", "Vehicle"))
        val d = res.diagrams.single()
        assertEquals(setOf("Car", "Engine", "Vehicle"), d.node.map { it.id }.toSet())
        assertEquals(listOf("Association", "Generalization"), d.edge.map { it.shape }.sorted())
    }
}
