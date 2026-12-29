package com.bryanamaya.tecnocinetico.machine;

/**
 * Las máquinas eléctricas (Forge Energy) que comparten bloque, inventario, interfaz y luz de estado.
 * Las posiciones de los huecos deben coincidir con las texturas que genera tools/machine_gui_gen.py.
 */
public enum MachineKind {
    /** Refinador Cinético: muele la mena en bruto y da 2 de polvo (+ subproducto con probabilidad). */
    REFINER("electric_refiner", new int[][]{{44, 35}}, new int[][]{{100, 35}, {130, 35}}, 68, 35, 20_000, 1_000),
    /** Horno Eléctrico: hueco de cocinar + bobinas (velocidad) + aislante (ahorro). */
    ELECTRIC_FURNACE("electric_furnace", new int[][]{{44, 35}, {14, 25}, {14, 45}}, new int[][]{{104, 35}}, 68, 35, 40_000, 1_000),
    /** Cargador de células: rellena células de impulso, gadgets y cualquier objeto con batería FE. */
    CHARGER("cell_charger", new int[][]{{44, 35}}, new int[][]{{104, 35}}, 68, 35, 40_000, 2_000),
    /** Fabricador de munición: hace munición en lote. */
    AMMO_FABRICATOR("ammo_fabricator", new int[][]{{26, 35}, {44, 35}, {62, 35}}, new int[][]{{116, 35}}, 85, 35, 20_000, 1_000),
    /** Cámara de Reacción: procesa titanio y uranio ajustando frecuencia e intensidad (4 datos extra). */
    REACTION_CHAMBER("reaction_chamber", new int[][]{{30, 30}}, new int[][]{{86, 30}, {112, 30}}, 54, 30, 100_000, 5_000, 4),
    /** Laboratorio Químico: 2 ingredientes + tanque de entrada -> producto + tanque de salida (4 datos extra: los tanques). */
    CHEMICAL_LAB("chemical_lab", new int[][]{{34, 25}, {34, 45}}, new int[][]{{90, 35}}, 58, 35, 40_000, 2_000, 4),
    /** Refinería: petróleo -> gasolina (+ brea); envasa hierro + gasolina en Depósitos de Combustible (4 datos extra: tanques). */
    REFINERY("refinery", new int[][]{{34, 35}}, new int[][]{{90, 25}, {90, 45}}, 58, 35, 40_000, 2_000, 4),
    /** Bomba de Extracción: saca petróleo de bolsas bajo ella; llena recipientes vacíos (4 datos extra: tanques). */
    OIL_PUMP("oil_pump", new int[][]{{90, 25}}, new int[][]{{90, 45}}, 58, 35, 40_000, 2_000, 4),
    /** Generador de Combustible: quema gasolina (400 FE/t) o combustible cinético (1200 FE/t) y empuja la energía (4 datos extra: tanques). */
    FUEL_GENERATOR("fuel_generator", new int[][]{{34, 25}}, new int[][]{{34, 45}}, 58, 35, 50_000, 0, 4),
    /** Reactor de Fisión: barra de combustible -> agotada; genera hasta 4000 FE/t (batería de 300.000 que solo se vacía hacia fuera). */
    FISSION_REACTOR("fission_reactor", new int[][]{{26, 30}}, new int[][]{{76, 30}}, 48, 30, 300_000, 0, 6),   // ≤ 327 670 (la interfaz manda energía/10 en 16 bits)
    /** Ensamblador Industrial (estructura 3x3x3): 9 ingredientes -> lo más complejo del mod. */
    INDUSTRIAL_ASSEMBLER("industrial_assembler", new int[][]{{30, 17}, {48, 17}, {66, 17}, {30, 35}, {48, 35}, {66, 35}, {30, 53}, {48, 53}, {66, 53}},
            new int[][]{{124, 35}}, 92, 35, 200_000, 10_000);

    public static final int ENERGY_X = 152, ENERGY_Y = 17, ENERGY_W = 14, ENERGY_H = 52;
    public static final int ARROW_W = 22, ARROW_H = 16;

    public final String id;
    public final int[][] inputs;
    public final int[][] outputs;
    public final int arrowX, arrowY;
    public final int capacity, maxReceive;
    /** Valores extra que la máquina sincroniza con su interfaz. */
    public final int extraData;

    MachineKind(String id, int[][] inputs, int[][] outputs, int arrowX, int arrowY, int capacity, int maxReceive) {
        this(id, inputs, outputs, arrowX, arrowY, capacity, maxReceive, 0);
    }

    MachineKind(String id, int[][] inputs, int[][] outputs, int arrowX, int arrowY, int capacity, int maxReceive, int extraData) {
        this.extraData = extraData;
        this.id = id;
        this.inputs = inputs;
        this.outputs = outputs;
        this.arrowX = arrowX;
        this.arrowY = arrowY;
        this.capacity = capacity;
        this.maxReceive = maxReceive;
    }

    public int slots() {
        return inputs.length + outputs.length;
    }

    public boolean isOutput(int slot) {
        return slot >= inputs.length;
    }
}
