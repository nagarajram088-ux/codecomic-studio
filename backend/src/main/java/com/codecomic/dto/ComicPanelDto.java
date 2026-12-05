package com.codecomic.dto;

public record ComicPanelDto(
    int panelNumber,
    String shotType,
    String chapterLabel,
    String sceneTitle,
    String characterName,
    String characterRole,
    String dialogue,
    String secondaryCharacterName,
    String secondaryDialogue,
    String narratorCaption,
    String sfxText,
    String codeOverlay,
    String visualPrompt,
    String svgArtwork,
    String aiImageDataUrl
) {
    public ComicPanelDto(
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
    ) {
        this(
            panelNumber, shotType, chapterLabel, sceneTitle, characterName, characterRole,
            dialogue, null, null, narratorCaption, sfxText, codeOverlay, visualPrompt,
            svgArtwork, aiImageDataUrl
        );
    }
}
