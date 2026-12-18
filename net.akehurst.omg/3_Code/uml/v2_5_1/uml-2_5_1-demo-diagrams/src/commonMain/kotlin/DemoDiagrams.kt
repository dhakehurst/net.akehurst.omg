/**
 * Copyright (C) 2026 Dr. David H. Akehurst (http://dr.david.h.akehurst.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */


package net.akehurst.omg.uml.v2_5_1.demo


import net.akehurst.omg.uml.v2_5_1.diagrams.UmlTreeTableRules

import net.akehurst.omg.uml.v2_5_1.xmi.UmlXmiReader

/**
 * Example UML models, one per diagram type, written as UML 2.5.1 XMI and read with the XMI reader.
 * Each example names the element (package or interaction) that the diagram shows. The diagram ids are the xmi:ids
 * (passed to the transform as `idOf`).
 */
object DemoDiagrams {

    /**
     * an example model; [elementId] is the xmi:id of the element the diagram shows (a Package, or an Interaction);
     * [activityFrame]: an activity diagram drawn with the round-cornered activity frame (UMLDI isActivityFrame)
     */
    class Example(val title: String, val elementId: String, val xmi: String, val view: View = View.GRAPH, val activityFrame: Boolean = false)

    /** how an example is shown: as a node/edge graph, a ladder (sequence diagram), a communication diagram, a tree or a table */
    enum class View { GRAPH, LADDER, COMMUNICATION, TREE, TABLE }

    internal const val HEAD = """<?xml version="1.0" encoding="UTF-8"?>
<xmi:XMI xmlns:xmi="http://www.omg.org/spec/XMI/20131001" xmlns:uml="http://www.omg.org/spec/UML/20161101">"""
    internal const val TAIL = "</xmi:XMI>"

    /** primitive types used by the examples, so that they don't need the OMG PrimitiveTypes library */
    private const val TYPES = """
    <packagedElement xmi:type="uml:Package" xmi:id="types" name="Types">
      <packagedElement xmi:type="uml:PrimitiveType" xmi:id="Integer" name="Integer"/>
      <packagedElement xmi:type="uml:PrimitiveType" xmi:id="String" name="String"/>
      <packagedElement xmi:type="uml:PrimitiveType" xmi:id="Boolean" name="Boolean"/>
    </packagedElement>"""

    val classDiagram = Example("Class", "vehicles", """$HEAD
  <uml:Model xmi:id="m" name="Demo">$TYPES
    <packagedElement xmi:type="uml:Package" xmi:id="vehicles" name="Vehicles">
      <packagedElement xmi:type="uml:Class" xmi:id="Vehicle" name="Vehicle" isAbstract="true">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Vehicle.wheels" name="wheels" type="Integer"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Vehicle.colour" name="colour" type="Colour"/>
        <ownedOperation xmi:type="uml:Operation" xmi:id="Vehicle.start" name="start"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Class" xmi:id="Car" name="Car">
        <generalization xmi:type="uml:Generalization" xmi:id="Car.g" general="Vehicle"/>
        <interfaceRealization xmi:type="uml:InterfaceRealization" xmi:id="Car.ir" client="Car" supplier="Drivable" contract="Drivable"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.engine" name="engine" type="Engine" aggregation="composite" association="CarEngine"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Class" xmi:id="Bicycle" name="Bicycle">
        <generalization xmi:type="uml:Generalization" xmi:id="Bicycle.g" general="Vehicle"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Class" xmi:id="Engine" name="Engine">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Engine.power" name="power" type="Integer"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Class" xmi:id="Person" name="Person">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Person.name" name="name" type="String"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Enumeration" xmi:id="Colour" name="Colour">
        <ownedLiteral xmi:type="uml:EnumerationLiteral" xmi:id="Colour.red" name="red"/>
        <ownedLiteral xmi:type="uml:EnumerationLiteral" xmi:id="Colour.green" name="green"/>
        <ownedLiteral xmi:type="uml:EnumerationLiteral" xmi:id="Colour.blue" name="blue"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Interface" xmi:id="Drivable" name="Drivable">
        <ownedOperation xmi:type="uml:Operation" xmi:id="Drivable.drive" name="drive"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Association" xmi:id="CarEngine" memberEnd="CarEngine.car Car.engine">
        <ownedEnd xmi:type="uml:Property" xmi:id="CarEngine.car" name="car" type="Car" association="CarEngine"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Association" xmi:id="Owns" name="owns" memberEnd="Owns.owner Owns.vehicles">
        <ownedEnd xmi:type="uml:Property" xmi:id="Owns.owner" name="owner" type="Person" association="Owns"/>
        <ownedEnd xmi:type="uml:Property" xmi:id="Owns.vehicles" name="vehicles" type="Vehicle" association="Owns"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val packageDiagram = Example("Package", "shop", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="shop" name="Shop">
      <packagedElement xmi:type="uml:Package" xmi:id="catalog" name="Catalog">
        <packagedElement xmi:type="uml:Class" xmi:id="Product" name="Product"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Package" xmi:id="orders" name="Orders">
        <packageImport xmi:type="uml:PackageImport" xmi:id="orders.i1" importedPackage="catalog"/>
        <packageImport xmi:type="uml:PackageImport" xmi:id="orders.i2" importedPackage="payments"/>
        <packagedElement xmi:type="uml:Class" xmi:id="Order" name="Order"/>
        <packagedElement xmi:type="uml:Class" xmi:id="OrderLine" name="OrderLine"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Package" xmi:id="payments" name="Payments">
        <packagedElement xmi:type="uml:Class" xmi:id="Payment" name="Payment"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Package" xmi:id="offers" name="Offers">
        <packageMerge xmi:type="uml:PackageMerge" xmi:id="offers.m" mergedPackage="catalog"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Dependency" xmi:id="shop.d1" client="payments" supplier="orders"/>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val objectDiagram = Example("Object", "garage", """$HEAD
  <uml:Model xmi:id="m" name="Demo">$TYPES
    <packagedElement xmi:type="uml:Package" xmi:id="classes" name="Classes">
      <packagedElement xmi:type="uml:Class" xmi:id="Car" name="Car">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.colour" name="colour" type="String"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.wheels" name="wheels" type="Integer"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Class" xmi:id="Person" name="Person">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Person.name" name="name" type="String"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Association" xmi:id="Owns" name="owns" memberEnd="Owns.owner Owns.car">
        <ownedEnd xmi:type="uml:Property" xmi:id="Owns.owner" name="owner" type="Person" association="Owns"/>
        <ownedEnd xmi:type="uml:Property" xmi:id="Owns.car" name="car" type="Car" association="Owns"/>
      </packagedElement>
    </packagedElement>
    <packagedElement xmi:type="uml:Package" xmi:id="garage" name="Garage">
      <packagedElement xmi:type="uml:InstanceSpecification" xmi:id="myCar" name="myCar" classifier="Car">
        <slot xmi:type="uml:Slot" xmi:id="myCar.s1" definingFeature="Car.colour">
          <value xmi:type="uml:LiteralString" xmi:id="myCar.s1.v" value="red"/>
        </slot>
        <slot xmi:type="uml:Slot" xmi:id="myCar.s2" definingFeature="Car.wheels">
          <value xmi:type="uml:LiteralInteger" xmi:id="myCar.s2.v" value="4"/>
        </slot>
      </packagedElement>
      <packagedElement xmi:type="uml:InstanceSpecification" xmi:id="bob" name="bob" classifier="Person">
        <slot xmi:type="uml:Slot" xmi:id="bob.s1" definingFeature="Person.name">
          <value xmi:type="uml:LiteralString" xmi:id="bob.s1.v" value="Bob"/>
        </slot>
      </packagedElement>
      <packagedElement xmi:type="uml:InstanceSpecification" xmi:id="bobsCar" name="bobsCar" classifier="Owns">
        <slot xmi:type="uml:Slot" xmi:id="bobsCar.s1" definingFeature="Owns.owner">
          <value xmi:type="uml:InstanceValue" xmi:id="bobsCar.s1.v" instance="bob"/>
        </slot>
        <slot xmi:type="uml:Slot" xmi:id="bobsCar.s2" definingFeature="Owns.car">
          <value xmi:type="uml:InstanceValue" xmi:id="bobsCar.s2.v" instance="myCar"/>
        </slot>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val componentDiagram = Example("Component", "orderSystem", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="orderSystem" name="OrderSystem">
      <packagedElement xmi:type="uml:Component" xmi:id="WebShop" name="WebShop"/>
      <packagedElement xmi:type="uml:Component" xmi:id="OrderService" name="OrderService">
        <interfaceRealization xmi:type="uml:InterfaceRealization" xmi:id="OrderService.ir" client="OrderService" supplier="IOrder" contract="IOrder"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Component" xmi:id="PaymentService" name="PaymentService">
        <interfaceRealization xmi:type="uml:InterfaceRealization" xmi:id="PaymentService.ir" client="PaymentService" supplier="IPayment" contract="IPayment"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Interface" xmi:id="IOrder" name="IOrder">
        <ownedOperation xmi:type="uml:Operation" xmi:id="IOrder.place" name="placeOrder"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Interface" xmi:id="IPayment" name="IPayment">
        <ownedOperation xmi:type="uml:Operation" xmi:id="IPayment.pay" name="pay"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Usage" xmi:id="u1" client="WebShop" supplier="IOrder"/>
      <packagedElement xmi:type="uml:Usage" xmi:id="u2" client="OrderService" supplier="IPayment"/>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val compositeStructureDiagram = Example("Composite structure", "Car", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="parts" name="Parts">
      <packagedElement xmi:type="uml:Class" xmi:id="Engine" name="Engine"/>
      <packagedElement xmi:type="uml:Class" xmi:id="Gearbox" name="Gearbox"/>
      <packagedElement xmi:type="uml:Class" xmi:id="Wheel" name="Wheel"/>
    </packagedElement>
    <packagedElement xmi:type="uml:Package" xmi:id="carStructure" name="CarStructure">
      <packagedElement xmi:type="uml:Class" xmi:id="Car" name="Car">
        <ownedAttribute xmi:type="uml:Port" xmi:id="Car.ignition" name="ignition" aggregation="composite"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.engine" name="engine" type="Engine" aggregation="composite"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.gearbox" name="gearbox" type="Gearbox" aggregation="composite"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Car.wheels" name="wheels" type="Wheel" aggregation="composite"/>
        <ownedConnector xmi:type="uml:Connector" xmi:id="Car.c0" name="start">
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c0.e1" role="Car.ignition"/>
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c0.e2" role="Car.engine"/>
        </ownedConnector>
        <ownedConnector xmi:type="uml:Connector" xmi:id="Car.c1" name="shaft">
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c1.e1" role="Car.engine"/>
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c1.e2" role="Car.gearbox"/>
        </ownedConnector>
        <ownedConnector xmi:type="uml:Connector" xmi:id="Car.c2" name="axle">
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c2.e1" role="Car.gearbox"/>
          <end xmi:type="uml:ConnectorEnd" xmi:id="Car.c2.e2" role="Car.wheels"/>
        </ownedConnector>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val deploymentDiagram = Example("Deployment", "datacentre", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="datacentre" name="Datacentre">
      <packagedElement xmi:type="uml:Device" xmi:id="AppServer" name="AppServer">
        <nestedNode xmi:type="uml:ExecutionEnvironment" xmi:id="JVM" name="JVM">
          <deployment xmi:type="uml:Deployment" xmi:id="JVM.d1" client="JVM" supplier="shop.jar" location="JVM" deployedArtifact="shop.jar"/>
        </nestedNode>
      </packagedElement>
      <packagedElement xmi:type="uml:Device" xmi:id="DbServer" name="DbServer">
        <deployment xmi:type="uml:Deployment" xmi:id="DbServer.d1" client="DbServer" supplier="schema.sql" location="DbServer" deployedArtifact="schema.sql"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Artifact" xmi:id="shop.jar" name="shop.jar" fileName="shop.jar"/>
      <packagedElement xmi:type="uml:Artifact" xmi:id="schema.sql" name="schema.sql" fileName="schema.sql"/>
      <packagedElement xmi:type="uml:CommunicationPath" xmi:id="lan" name="LAN" memberEnd="lan.a lan.b">
        <ownedEnd xmi:type="uml:Property" xmi:id="lan.a" name="app" type="AppServer" association="lan"/>
        <ownedEnd xmi:type="uml:Property" xmi:id="lan.b" name="db" type="DbServer" association="lan"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val profileDiagram = Example("Profile", "shopProfile", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="UML" name="UML">
      <packagedElement xmi:type="uml:Class" xmi:id="UML.Class" name="Class"/>
      <packagedElement xmi:type="uml:Class" xmi:id="UML.Component" name="Component"/>
    </packagedElement>
    <packagedElement xmi:type="uml:Profile" xmi:id="shopProfile" name="ShopProfile">
      <metaclassReference xmi:type="uml:ElementImport" xmi:id="shopProfile.r1" importedElement="UML.Class"/>
      <metaclassReference xmi:type="uml:ElementImport" xmi:id="shopProfile.r2" importedElement="UML.Component"/>
      <packagedElement xmi:type="uml:Stereotype" xmi:id="Entity" name="Entity">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Entity.base_Class" name="base_Class" type="UML.Class" association="E_Entity"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="Entity.table" name="table"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Stereotype" xmi:id="Service" name="Service">
        <ownedAttribute xmi:type="uml:Property" xmi:id="Service.base_Component" name="base_Component" type="UML.Component" association="E_Service"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Extension" xmi:id="E_Entity" name="E_Entity" memberEnd="E_Entity.ext Entity.base_Class">
        <ownedEnd xmi:type="uml:ExtensionEnd" xmi:id="E_Entity.ext" name="extension_Entity" type="Entity" aggregation="composite" association="E_Entity"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Extension" xmi:id="E_Service" name="E_Service" memberEnd="E_Service.ext Service.base_Component">
        <ownedEnd xmi:type="uml:ExtensionEnd" xmi:id="E_Service.ext" name="extension_Service" type="Service" aggregation="composite" association="E_Service"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    val activityDiagram = Example("Activity", "ProcessOrder", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="ordering" name="Ordering">
      <packagedElement xmi:type="uml:Activity" xmi:id="ProcessOrder" name="ProcessOrder" partition="customer shop">
        <ownedParameter xmi:type="uml:Parameter" xmi:id="ProcessOrder.order" name="order" direction="in"/>
        <ownedParameter xmi:type="uml:Parameter" xmi:id="ProcessOrder.parcel" name="parcel" direction="out"/>
        <group xmi:type="uml:ActivityPartition" xmi:id="customer" name="Customer" node="start placeOrder pay"/>
        <group xmi:type="uml:ActivityPartition" xmi:id="shop" name="Shop" node="check ok fork ship invoice join done"/>
        <node xmi:type="uml:InitialNode" xmi:id="start" name="start" inPartition="customer"/>
        <node xmi:type="uml:ActivityParameterNode" xmi:id="pOrder" name="order" parameter="ProcessOrder.order"/>
        <node xmi:type="uml:ActivityParameterNode" xmi:id="pParcel" name="parcel" parameter="ProcessOrder.parcel"/>
        <node xmi:type="uml:OpaqueAction" xmi:id="placeOrder" name="place order" inPartition="customer">
          <inputValue xmi:type="uml:InputPin" xmi:id="placeOrder.order" name="order"/>
        </node>
        <node xmi:type="uml:OpaqueAction" xmi:id="check" name="check stock" inPartition="shop"/>
        <node xmi:type="uml:DecisionNode" xmi:id="ok" name="in stock?" inPartition="shop"/>
        <node xmi:type="uml:ForkNode" xmi:id="fork" name="fork" inPartition="shop"/>
        <node xmi:type="uml:OpaqueAction" xmi:id="ship" name="ship" inPartition="shop">
          <outputValue xmi:type="uml:OutputPin" xmi:id="ship.parcel" name="parcel"/>
        </node>
        <node xmi:type="uml:OpaqueAction" xmi:id="invoice" name="send invoice" inPartition="shop"/>
        <node xmi:type="uml:AcceptEventAction" xmi:id="pay" name="payment received" inPartition="customer"/>
        <node xmi:type="uml:JoinNode" xmi:id="join" name="join" inPartition="shop"/>
        <node xmi:type="uml:ActivityFinalNode" xmi:id="done" name="done" inPartition="shop"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f1" source="start" target="placeOrder"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f2" source="placeOrder" target="check"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f3" source="check" target="ok"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f4" source="ok" target="fork">
          <guard xmi:type="uml:LiteralString" xmi:id="f4.g" value="yes"/>
        </edge>
        <edge xmi:type="uml:ControlFlow" xmi:id="f5" source="ok" target="done">
          <guard xmi:type="uml:LiteralString" xmi:id="f5.g" value="no"/>
        </edge>
        <edge xmi:type="uml:ControlFlow" xmi:id="f6" source="fork" target="ship"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f7" source="fork" target="invoice"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f8" source="invoice" target="pay"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f9" source="ship" target="join"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f10" source="pay" target="join"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="f11" source="join" target="done"/>
        <edge xmi:type="uml:ObjectFlow" xmi:id="o1" source="pOrder" target="placeOrder.order"/>
        <edge xmi:type="uml:ObjectFlow" xmi:id="o2" source="ship.parcel" target="pParcel"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")


    /** A use case diagram: actors, a subject (the system) holding its use cases, include and extend. */
    val useCaseDiagram = Example("Use case", "atm", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="atm" name="Banking">
      <packagedElement xmi:type="uml:Actor" xmi:id="Customer" name="Customer"/>
      <packagedElement xmi:type="uml:Actor" xmi:id="Bank" name="Bank"/>
      <packagedElement xmi:type="uml:Component" xmi:id="ATM" name="ATM"/>
      <packagedElement xmi:type="uml:UseCase" xmi:id="Withdraw" name="Withdraw cash" subject="ATM">
        <include xmi:type="uml:Include" xmi:id="Withdraw.i" addition="Authenticate"/>
        <extensionPoint xmi:type="uml:ExtensionPoint" xmi:id="Withdraw.ep" name="receipt"/>
      </packagedElement>
      <packagedElement xmi:type="uml:UseCase" xmi:id="Balance" name="Check balance" subject="ATM">
        <include xmi:type="uml:Include" xmi:id="Balance.i" addition="Authenticate"/>
      </packagedElement>
      <packagedElement xmi:type="uml:UseCase" xmi:id="Authenticate" name="Authenticate" subject="ATM"/>
      <packagedElement xmi:type="uml:UseCase" xmi:id="Receipt" name="Print receipt" subject="ATM">
        <extend xmi:type="uml:Extend" xmi:id="Receipt.e" extendedCase="Withdraw" extensionLocation="Withdraw.ep">
          <condition xmi:type="uml:Constraint" xmi:id="Receipt.e.c">
            <specification xmi:type="uml:OpaqueExpression" xmi:id="Receipt.e.c.s">
              <body>receipt requested</body>
            </specification>
          </condition>
        </extend>
      </packagedElement>
      <packagedElement xmi:type="uml:Association" xmi:id="a1" memberEnd="a1.c a1.u">
        <ownedEnd xmi:type="uml:Property" xmi:id="a1.c" type="Customer" association="a1"/>
        <ownedEnd xmi:type="uml:Property" xmi:id="a1.u" type="Withdraw" association="a1"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Association" xmi:id="a2" memberEnd="a2.c a2.u">
        <ownedEnd xmi:type="uml:Property" xmi:id="a2.c" type="Customer" association="a2"/>
        <ownedEnd xmi:type="uml:Property" xmi:id="a2.u" type="Balance" association="a2"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Association" xmi:id="a3" memberEnd="a3.u a3.b">
        <ownedEnd xmi:type="uml:Property" xmi:id="a3.u" type="Withdraw" association="a3"/>
        <ownedEnd xmi:type="uml:Property" xmi:id="a3.b" type="Bank" association="a3"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    /** A state machine diagram: initial, simple and composite states, internal behaviors, triggers, guard, effect, final state. */
    val stateMachineDiagram = Example("State machine", "Door", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="events" name="Events">
      <packagedElement xmi:type="uml:Signal" xmi:id="sOpen" name="open"/>
      <packagedElement xmi:type="uml:Signal" xmi:id="sClose" name="close"/>
      <packagedElement xmi:type="uml:Signal" xmi:id="sLock" name="lock"/>
      <packagedElement xmi:type="uml:Signal" xmi:id="sUnlock" name="unlock"/>
      <packagedElement xmi:type="uml:Signal" xmi:id="sTick" name="tick"/>
      <packagedElement xmi:type="uml:Signal" xmi:id="sRemove" name="remove"/>
      <packagedElement xmi:type="uml:SignalEvent" xmi:id="eOpen" signal="sOpen"/>
      <packagedElement xmi:type="uml:SignalEvent" xmi:id="eClose" signal="sClose"/>
      <packagedElement xmi:type="uml:SignalEvent" xmi:id="eLock" signal="sLock"/>
      <packagedElement xmi:type="uml:SignalEvent" xmi:id="eUnlock" signal="sUnlock"/>
      <packagedElement xmi:type="uml:SignalEvent" xmi:id="eTick" signal="sTick"/>
      <packagedElement xmi:type="uml:SignalEvent" xmi:id="eRemove" signal="sRemove"/>
      <packagedElement xmi:type="uml:TimeEvent" xmi:id="e5s" isRelative="true">
        <when xmi:type="uml:TimeExpression" xmi:id="e5s.w">
          <expr xmi:type="uml:LiteralString" xmi:id="e5s.w.e" value="5 s"/>
        </when>
      </packagedElement>
    </packagedElement>
    <packagedElement xmi:type="uml:Package" xmi:id="doors" name="Doors">
      <packagedElement xmi:type="uml:StateMachine" xmi:id="Door" name="Door">
        <connectionPoint xmi:type="uml:Pseudostate" xmi:id="Door.service" name="afterService" kind="entryPoint"/>
        <region xmi:type="uml:Region" xmi:id="Door.r" name="main">
          <subvertex xmi:type="uml:Pseudostate" xmi:id="init" kind="initial"/>
          <subvertex xmi:type="uml:State" xmi:id="Closed" name="Closed"/>
          <subvertex xmi:type="uml:State" xmi:id="Opened" name="Opened">
            <connectionPoint xmi:type="uml:Pseudostate" xmi:id="Opened.stuck" name="stuck" kind="exitPoint"/>
            <region xmi:type="uml:Region" xmi:id="Opened.r" name="opening">
              <subvertex xmi:type="uml:Pseudostate" xmi:id="Opened.init" kind="initial"/>
              <subvertex xmi:type="uml:State" xmi:id="Ajar" name="Ajar"/>
              <subvertex xmi:type="uml:State" xmi:id="Wide" name="Wide"/>
              <transition xmi:type="uml:Transition" xmi:id="t6" source="Opened.init" target="Ajar"/>
              <transition xmi:type="uml:Transition" xmi:id="t7" source="Ajar" target="Wide">
                <trigger xmi:type="uml:Trigger" xmi:id="t7.tr" event="e5s"/>
              </transition>
              <transition xmi:type="uml:Transition" xmi:id="t9" source="Wide" target="Opened.stuck">
                <guard xmi:type="uml:Constraint" xmi:id="t9.g">
                  <specification xmi:type="uml:OpaqueExpression" xmi:id="t9.g.s">
                    <body>blocked</body>
                  </specification>
                </guard>
              </transition>
            </region>
          </subvertex>
          <subvertex xmi:type="uml:State" xmi:id="Locked" name="Locked">
            <entry xmi:type="uml:OpaqueBehavior" xmi:id="Locked.en" name="lightOn"/>
            <exit xmi:type="uml:OpaqueBehavior" xmi:id="Locked.ex" name="lightOff"/>
          </subvertex>
          <subvertex xmi:type="uml:FinalState" xmi:id="final"/>
          <transition xmi:type="uml:Transition" xmi:id="t0" source="init" target="Closed"/>
          <transition xmi:type="uml:Transition" xmi:id="t1" source="Closed" target="Opened">
            <trigger xmi:type="uml:Trigger" xmi:id="t1.tr" event="eOpen"/>
          </transition>
          <transition xmi:type="uml:Transition" xmi:id="t2" source="Opened" target="Closed">
            <trigger xmi:type="uml:Trigger" xmi:id="t2.tr" event="eClose"/>
          </transition>
          <transition xmi:type="uml:Transition" xmi:id="t3" source="Closed" target="Locked">
            <trigger xmi:type="uml:Trigger" xmi:id="t3.tr" event="eLock"/>
            <guard xmi:type="uml:Constraint" xmi:id="t3.g">
              <specification xmi:type="uml:OpaqueExpression" xmi:id="t3.g.s">
                <body>keyPresent</body>
              </specification>
            </guard>
            <effect xmi:type="uml:OpaqueBehavior" xmi:id="t3.ef" name="engageBolt"/>
          </transition>
          <transition xmi:type="uml:Transition" xmi:id="t4" source="Locked" target="Closed">
            <trigger xmi:type="uml:Trigger" xmi:id="t4.tr" event="eUnlock"/>
          </transition>
          <transition xmi:type="uml:Transition" xmi:id="t5" kind="internal" source="Locked" target="Locked">
            <trigger xmi:type="uml:Trigger" xmi:id="t5.tr" event="eTick"/>
            <effect xmi:type="uml:OpaqueBehavior" xmi:id="t5.ef" name="blink"/>
          </transition>
          <transition xmi:type="uml:Transition" xmi:id="t10" source="Opened.stuck" target="Locked"/>
          <transition xmi:type="uml:Transition" xmi:id="t11" source="Door.service" target="Locked"/>
          <transition xmi:type="uml:Transition" xmi:id="t8" source="Closed" target="final">
            <trigger xmi:type="uml:Trigger" xmi:id="t8.tr" event="eRemove"/>
          </transition>
        </region>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    /** An interaction overview diagram: an activity whose actions call interactions (drawn as 'ref' frames). */
    val interactionOverviewDiagram = Example("Interaction overview", "shopFlow", """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="interactions" name="Interactions">
      <packagedElement xmi:type="uml:Interaction" xmi:id="Browse" name="Browse"/>
      <packagedElement xmi:type="uml:Interaction" xmi:id="Checkout" name="Checkout"/>
      <packagedElement xmi:type="uml:Interaction" xmi:id="Cancel" name="Cancel"/>
    </packagedElement>
    <packagedElement xmi:type="uml:Package" xmi:id="shopFlow" name="ShopFlow">
      <packagedElement xmi:type="uml:Activity" xmi:id="Shopping" name="Shopping">
        <node xmi:type="uml:InitialNode" xmi:id="io.start" name="start"/>
        <node xmi:type="uml:CallBehaviorAction" xmi:id="io.browse" name="browse" behavior="Browse"/>
        <node xmi:type="uml:DecisionNode" xmi:id="io.buy" name="buy?"/>
        <node xmi:type="uml:CallBehaviorAction" xmi:id="io.checkout" name="checkout" behavior="Checkout"/>
        <node xmi:type="uml:CallBehaviorAction" xmi:id="io.cancel" name="cancel" behavior="Cancel"/>
        <node xmi:type="uml:MergeNode" xmi:id="io.merge" name="merge"/>
        <node xmi:type="uml:ActivityFinalNode" xmi:id="io.done" name="done"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f1" source="io.start" target="io.browse"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f2" source="io.browse" target="io.buy"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f3" source="io.buy" target="io.checkout">
          <guard xmi:type="uml:LiteralString" xmi:id="io.f3.g" value="yes"/>
        </edge>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f4" source="io.buy" target="io.cancel">
          <guard xmi:type="uml:LiteralString" xmi:id="io.f4.g" value="no"/>
        </edge>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f5" source="io.checkout" target="io.merge"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f6" source="io.cancel" target="io.merge"/>
        <edge xmi:type="uml:ControlFlow" xmi:id="io.f7" source="io.merge" target="io.done"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    /** A sequence diagram, drawn as a ladder. */
    val sequenceDiagram = Example("Sequence", "checkout", view = View.LADDER, xmi = """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="shopping" name="Shopping">
      <packagedElement xmi:type="uml:Class" xmi:id="Customer" name="Customer"/>
      <packagedElement xmi:type="uml:Class" xmi:id="Shop" name="Shop"/>
      <packagedElement xmi:type="uml:Class" xmi:id="PaymentService" name="PaymentService"/>
      <packagedElement xmi:type="uml:Collaboration" xmi:id="roles" name="Roles">
        <ownedAttribute xmi:type="uml:Property" xmi:id="roles.customer" name="customer" type="Customer"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="roles.shop" name="shop" type="Shop"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="roles.payment" name="payment" type="PaymentService"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Interaction" xmi:id="checkout" name="Checkout">
        <lifeline xmi:type="uml:Lifeline" xmi:id="customer" name="customer" represents="roles.customer"/>
        <lifeline xmi:type="uml:Lifeline" xmi:id="shop" name="shop" represents="roles.shop"/>
        <lifeline xmi:type="uml:Lifeline" xmi:id="payment" name="payment" represents="roles.payment"/>
        <fragment xmi:type="uml:CombinedFragment" xmi:id="loop1" name="loop1" interactionOperator="loop" covered="customer shop">
          <operand xmi:type="uml:InteractionOperand" xmi:id="loop1.o1" name="loop1.o1">
            <guard xmi:type="uml:InteractionConstraint" xmi:id="loop1.o1.g">
              <specification xmi:type="uml:LiteralString" xmi:id="loop1.o1.g.s" value="more items"/>
            </guard>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="addItem.s" name="addItem.s" covered="customer" message="addItem"/>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="addItem.r" name="addItem.r" covered="shop" message="addItem"/>
          </operand>
        </fragment>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="placeOrder.s" name="placeOrder.s" covered="customer" message="placeOrder"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="placeOrder.r" name="placeOrder.r" covered="shop" message="placeOrder"/>
        <fragment xmi:type="uml:BehaviorExecutionSpecification" xmi:id="shopBusy" name="shopBusy" covered="shop" start="placeOrder.r" finish="confirm.s"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="checkStock.s" name="checkStock.s" covered="shop" message="checkStock"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="checkStock.r" name="checkStock.r" covered="shop" message="checkStock"/>
        <fragment xmi:type="uml:CombinedFragment" xmi:id="alt1" name="alt1" interactionOperator="alt" covered="customer shop payment">
          <operand xmi:type="uml:InteractionOperand" xmi:id="alt1.o1" name="alt1.o1">
            <guard xmi:type="uml:InteractionConstraint" xmi:id="alt1.o1.g">
              <specification xmi:type="uml:LiteralString" xmi:id="alt1.o1.g.s" value="in stock"/>
            </guard>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="pay.s" name="pay.s" covered="shop" message="pay"/>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="pay.r" name="pay.r" covered="payment" message="pay"/>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="paid.s" name="paid.s" covered="payment" message="paid"/>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="paid.r" name="paid.r" covered="shop" message="paid"/>
          </operand>
          <operand xmi:type="uml:InteractionOperand" xmi:id="alt1.o2" name="alt1.o2">
            <guard xmi:type="uml:InteractionConstraint" xmi:id="alt1.o2.g">
              <specification xmi:type="uml:LiteralString" xmi:id="alt1.o2.g.s" value="else"/>
            </guard>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="outOfStock.s" name="outOfStock.s" covered="shop" message="outOfStock"/>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="outOfStock.r" name="outOfStock.r" covered="customer" message="outOfStock"/>
          </operand>
        </fragment>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="confirm.s" name="confirm.s" covered="shop" message="confirm"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="confirm.r" name="confirm.r" covered="customer" message="confirm"/>
        <message xmi:type="uml:Message" xmi:id="addItem" name="addItem" messageSort="synchCall" sendEvent="addItem.s" receiveEvent="addItem.r"/>
        <message xmi:type="uml:Message" xmi:id="placeOrder" name="placeOrder" messageSort="synchCall" sendEvent="placeOrder.s" receiveEvent="placeOrder.r"/>
        <message xmi:type="uml:Message" xmi:id="checkStock" name="checkStock" messageSort="synchCall" sendEvent="checkStock.s" receiveEvent="checkStock.r"/>
        <message xmi:type="uml:Message" xmi:id="pay" name="pay" messageSort="asynchSignal" sendEvent="pay.s" receiveEvent="pay.r"/>
        <message xmi:type="uml:Message" xmi:id="paid" name="paid" messageSort="asynchSignal" sendEvent="paid.s" receiveEvent="paid.r"/>
        <message xmi:type="uml:Message" xmi:id="outOfStock" name="outOfStock" messageSort="reply" sendEvent="outOfStock.s" receiveEvent="outOfStock.r"/>
        <message xmi:type="uml:Message" xmi:id="confirm" name="confirm" messageSort="reply" sendEvent="confirm.s" receiveEvent="confirm.r"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    /**
     * A sequence diagram with gates and lost and found messages: 'order' comes in through the formal gate 'in',
     * 'result' leaves through the formal gate 'out', 'audit' ends on a gate of the 'opt' fragment, 'tick' is found
     * (no send event) and 'notify' is lost (no receive event).
     */
    val sequenceGatesDiagram = Example("Sequence gates", "handleOrder", view = View.LADDER, xmi = """$HEAD
  <uml:Model xmi:id="m" name="Demo">
    <packagedElement xmi:type="uml:Package" xmi:id="shopping" name="Shopping">
      <packagedElement xmi:type="uml:Class" xmi:id="Shop" name="Shop"/>
      <packagedElement xmi:type="uml:Class" xmi:id="Store" name="Store"/>
      <packagedElement xmi:type="uml:Collaboration" xmi:id="roles" name="Roles">
        <ownedAttribute xmi:type="uml:Property" xmi:id="roles.shop" name="shop" type="Shop"/>
        <ownedAttribute xmi:type="uml:Property" xmi:id="roles.store" name="store" type="Store"/>
      </packagedElement>
      <packagedElement xmi:type="uml:Interaction" xmi:id="handleOrder" name="HandleOrder">
        <lifeline xmi:type="uml:Lifeline" xmi:id="shop" name="shop" represents="roles.shop"/>
        <lifeline xmi:type="uml:Lifeline" xmi:id="store" name="store" represents="roles.store"/>
        <formalGate xmi:type="uml:Gate" xmi:id="in" name="in"/>
        <formalGate xmi:type="uml:Gate" xmi:id="out" name="out"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="order.r" name="order.r" covered="shop" message="order"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="reserve.s" name="reserve.s" covered="shop" message="reserve"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="reserve.r" name="reserve.r" covered="store" message="reserve"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="tick.r" name="tick.r" covered="store" message="tick"/>
        <fragment xmi:type="uml:CombinedFragment" xmi:id="opt1" name="opt1" interactionOperator="opt" covered="shop store">
          <cfragmentGate xmi:type="uml:Gate" xmi:id="opt1.g" name="log"/>
          <operand xmi:type="uml:InteractionOperand" xmi:id="opt1.o1" name="opt1.o1">
            <guard xmi:type="uml:InteractionConstraint" xmi:id="opt1.o1.g">
              <specification xmi:type="uml:LiteralString" xmi:id="opt1.o1.g.s" value="audited"/>
            </guard>
            <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="audit.s" name="audit.s" covered="store" message="audit"/>
          </operand>
        </fragment>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="notify.s" name="notify.s" covered="store" message="notify"/>
        <fragment xmi:type="uml:MessageOccurrenceSpecification" xmi:id="result.s" name="result.s" covered="shop" message="result"/>
        <message xmi:type="uml:Message" xmi:id="order" name="order" messageSort="asynchSignal" sendEvent="in" receiveEvent="order.r"/>
        <message xmi:type="uml:Message" xmi:id="reserve" name="reserve" messageSort="asynchSignal" sendEvent="reserve.s" receiveEvent="reserve.r"/>
        <message xmi:type="uml:Message" xmi:id="tick" name="tick" messageSort="asynchSignal" receiveEvent="tick.r"/>
        <message xmi:type="uml:Message" xmi:id="audit" name="audit" messageSort="asynchSignal" sendEvent="audit.s" receiveEvent="opt1.g"/>
        <message xmi:type="uml:Message" xmi:id="notify" name="notify" messageSort="asynchSignal" sendEvent="notify.s"/>
        <message xmi:type="uml:Message" xmi:id="result" name="result" messageSort="asynchSignal" sendEvent="result.s" receiveEvent="out"/>
      </packagedElement>
    </packagedElement>
  </uml:Model>
$TAIL""")

    /** the class diagram's model, shown as its containment tree ([UmlTreeTableRules.containmentTree]) */
    /** The sequence diagram's interaction, drawn as a communication diagram. */
    val communicationDiagram = Example("Communication", sequenceDiagram.elementId, sequenceDiagram.xmi, View.COMMUNICATION)

    /** The activity diagram, drawn with the round-cornered activity frame instead of the 'act' frame (UMLDI isActivityFrame). */
    val activityFrameDiagram = Example("Activity frame", activityDiagram.elementId, activityDiagram.xmi, activityFrame = true)

    val containmentTree = Example("Containment tree", classDiagram.elementId, classDiagram.xmi, View.TREE)

    /** the class diagram's model, shown as a table of attributes ([UmlTreeTableRules.attributeTable]) */
    val attributeTable = Example("Attribute table", classDiagram.elementId, classDiagram.xmi, View.TABLE)

    val examples = listOf(
        classDiagram, packageDiagram, objectDiagram, componentDiagram,
        compositeStructureDiagram, deploymentDiagram, profileDiagram, activityDiagram, activityFrameDiagram, useCaseDiagram, stateMachineDiagram, sequenceDiagram, sequenceGatesDiagram, communicationDiagram, interactionOverviewDiagram,
        containmentTree, attributeTable
    )

    /** a new XMI reader (each example is read by its own reader, as the examples reuse ids) */
    fun reader() = UmlXmiReader()

    /** reads the example's XMI and returns the element the diagram shows */
    fun read(example: Example): Read {
        val reader = reader()
        val res = reader.read("${example.elementId}.xmi", example.xmi)
        val element = res.elementById(example.elementId) ?: error("No element '${example.elementId}' in example '${example.title}'")
        return Read(element, reader, res.issues.map { it.toString() }, res::idOf)
    }

    /** [idOf] gives the xmi:id of an element that was read */
    class Read(val element: Any, val reader: UmlXmiReader, val issues: List<String>, val idOf: (Any) -> String?)
}
