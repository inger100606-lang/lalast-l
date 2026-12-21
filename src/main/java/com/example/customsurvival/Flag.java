package com.example.customsurvival;

import org.bukkit.Material;

/** 청크 소유자가 다른 플레이어에게 허용할 수 있는 행동 목록. */
public enum Flag {
    BREAK("블록 부수기", Material.DIAMOND_PICKAXE),
    PLACE("블록 설치", Material.GRASS_BLOCK),
    USE_BLOCK("블록 사용 (문/상자/레버/작업대 등)", Material.CHEST),
    USE_ENTITY("엔티티 상호작용 (주민/탈것/아이템 액자 등)", Material.LEAD),
    ATTACK("엔티티 공격 (플레이어 제외)", Material.IRON_SWORD);

    private final String label;
    private final Material icon;

    Flag(String label, Material icon) {
        this.label = label;
        this.icon = icon;
    }

    public String label() {
        return label;
    }

    public Material icon() {
        return icon;
    }
}
