---
navigation:
  title: ME Assembly Line Optical Bus
  icon: me_assembly_line_optical_bus
  parent: ae2:example-setups/example-setups-index.md
item_ids:
  - gregifiedenergistics:me_assembly_line_optical_bus
---

# ME Assembly Line Optical Bus

The ZPM bus reads recipe research from a GregTech Data Bank. Drag to rotate the scene and follow the optical pipe from the top of the bus to the Data Bank's transmitter.

<GameScene zoom="2.5" interactive={true}>
  <ImportStructure src="assembly-line.snbt" pos="0 0 2" />
  <ImportStructure src="optical-data-bank.snbt" />
  <IsometricCamera yaw="205" pitch="30" />
  <BlockAnnotation x="1" y="2" z="4" color="#aa88ee">
    Fit the bus in the Assembly Line's data hatch position. Its front face connects to ME.
  </BlockAnnotation>
  <BlockAnnotation x="1" y="3" z="4" color="#8cda9c">
    The optical port starts on the back. Right-click the center of another face with a GregTech screwdriver to move it. This setup uses the top face.
  </BlockAnnotation>
  <BlockAnnotation x="6" y="3" z="3" color="#8cda9c">
    Connect the optical pipe to the Optical Data Transmission Hatch in the Data Bank. Open the pipe connections with a GregTech wrench if needed.
  </BlockAnnotation>
  <BlockAnnotation x="7" y="3" z="3" color="#eebd77">
    Put researched Data Sticks in the Data Bank's Advanced Data Access Hatch. Power the formed Data Bank to make that research available to the bus.
  </BlockAnnotation>
</GameScene>

Connect the ME cable and return the Assembly Line output to the network as with the <ItemLink id="me_assembly_line_bus" />. Request a recipe that the Data Bank supplies from your ME terminal.
