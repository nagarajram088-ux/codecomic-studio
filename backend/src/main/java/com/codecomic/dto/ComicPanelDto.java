package com.codecomic.dto;

public record ComicPanelDto(
    int panelNumber,
    String shotType,
    String chapterLabel,
    String sceneTitle,
    String characterName,
    String characterRole,
    String dialogue,
    String narratorCaption,
    String sfxText,
    String codeOverlay,
    String visualPrompt,
    String svgArtwork,
    String aiImageDataUrl
) {}
