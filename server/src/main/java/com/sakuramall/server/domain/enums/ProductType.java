package com.sakuramall.server.domain.enums;

public enum ProductType {
    GAME("正版游戏"),
    ANIME("正版番剧"),
    MERCH("官方周边");

    private final String label;

    ProductType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
