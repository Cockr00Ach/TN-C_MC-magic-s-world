package com.tnc.tnc.npc;

public enum DwarfTrade {
    ORE_SORTER("ore_sorter", "选矿工", "把碎石筛出去，好矿另放一筐。"),
    CHARCOAL_BURNER("charcoal_burner", "炭工", "细炭末留给小火，整块的送去炉膛。"),
    HAFT_CARVER("haft_carver", "制柄匠", "你摸摸这截木头。刨柄得顺着纹走。"),
    LEATHERWORKER("leatherworker", "皮匠", "这卷皮先裁成条，缠柄时手心才握得稳。"),
    PORTER("porter", "运料工", "矿筐绑两道绳。过桥时，我可不想听见它落水。"),
    RIVET_SMITH("rivet_smith", "修械匠", "钳口松了半分，给你换一枚合身的铆钉。");

    public final String id;
    public final String title;
    public final String greeting;

    DwarfTrade(String id, String title, String greeting) {
        this.id = id;
        this.title = title;
        this.greeting = greeting;
    }

    net.minecraft.world.level.block.Block station() {
        return switch (this) {
            case ORE_SORTER -> net.minecraft.world.level.block.Blocks.STONECUTTER;
            case CHARCOAL_BURNER -> net.minecraft.world.level.block.Blocks.SMOKER;
            case HAFT_CARVER -> net.minecraft.world.level.block.Blocks.FLETCHING_TABLE;
            case LEATHERWORKER -> net.minecraft.world.level.block.Blocks.LOOM;
            case PORTER -> net.minecraft.world.level.block.Blocks.BARREL;
            case RIVET_SMITH -> net.minecraft.world.level.block.Blocks.SMITHING_TABLE;
        };
    }
}
