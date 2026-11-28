---
navigation:
  title: ME Assembly Line Bus
  icon: me_assembly_line_bus
  parent: ae2:example-setups/example-setups-index.md
item_ids:
  - gregifiedenergistics:me_assembly_line_bus
---

# ME Assembly Line Bus

The LuV bus lets an ME network autocraft GregTech Assembly Line recipes. Drag to rotate the scene and hover over the outlined parts to see how to connect them.

<GameScene zoom="3.5" interactive={true}>
  <ImportStructure src="assembly-line.snbt" pos="0 0 2" />
  <Block x="1" y="2" z="4" id="me_assembly_line_bus" p:facing="north" />
  <IsometricCamera yaw="220" pitch="25" />
  <BlockAnnotation x="1" y="2" z="4" color="#aa88ee">
    Place the bus in a data hatch position on the controller side, replacing an Assembly Line Grating.
  </BlockAnnotation>
  <BlockAnnotation x="1" y="2" z="3" color="#aa88ee">
    Connect an ME cable to the face with the ME overlay. The bus needs a powered network and a channel.
  </BlockAnnotation>
  <BoxAnnotation min="0 0 4" max="2 1 5" color="#77bdee">
    Keep the Assembly Line's fluid input hatches. With ordered fluids enabled, use one single-tank hatch per recipe fluid.
  </BoxAnnotation>
  <BoxAnnotation min="0 0 5" max="4 1 6" color="#eebd77">
    Keep the ULV item input buses under the line. The ME bus sends each ingredient to its recipe slot in order, starting at the controller end.
  </BoxAnnotation>
  <BlockAnnotation x="4" y="0" z="5" color="#8cda9c">
    Route the output from the last bus back into ME so the crafting CPU can finish the job.
  </BlockAnnotation>
</GameScene>

1. Open the bus and insert a researched Data Stick, or insert an AE2 processing pattern with the inputs in the recipe's item and fluid order. Supply the matching research data for recipes that require it.
2. Stock the ingredients in ME and request the result from an ME terminal. The bus publishes the recipe and distributes the supplied inputs to the line.

To share research from a Data Bank, use the <ItemLink id="me_assembly_line_optical_bus" />.
