package io.github.yanney.cobblemonluckyskyblock.show;

import io.github.yanney.cobblemonluckyskyblock.CobblemonLuckySkyblock;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Serveur → client : petite notification à droite, une image et deux ou trois mots.
 *
 * @param icon {@link #SPARKLE}, {@link #BALL}, {@link #BOLT}, {@link #STAR} ou {@link #ITEM}
 * @param item objet à montrer avec {@link #ITEM}, vide sinon
 */
public record NoticePayload(int icon, ItemStack item, Component text) implements CustomPacketPayload {
    public static final int SPARKLE = 0, BALL = 1, BOLT = 2, STAR = 3, ITEM = 4;
    public static final Type<NoticePayload> TYPE = new Type<>(CobblemonLuckySkyblock.id("notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoticePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, NoticePayload::icon,
            ItemStack.OPTIONAL_STREAM_CODEC, NoticePayload::item,
            ComponentSerialization.STREAM_CODEC, NoticePayload::text,
            NoticePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
