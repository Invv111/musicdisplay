package com.haloclient.client.compat;

import net.minecraft.util.StringUtil;

/** Stand-in for 1.21.9's net.minecraft.client.input.CharacterEvent (1.21.6-1.21.8 pass a char). */
public record CharacterEvent(char character, int modifiers) {
    public String codepointAsString() {
        return String.valueOf(character);
    }

    public boolean isAllowedChatCharacter() {
        return StringUtil.isAllowedChatCharacter(character);
    }
}
