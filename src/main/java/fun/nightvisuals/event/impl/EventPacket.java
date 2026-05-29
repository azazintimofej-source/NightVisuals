package fun.nightvisuals.event.impl;

import fun.nightvisuals.event.Event;
import net.minecraft.network.packet.Packet;

@SuppressWarnings("unused")
public class EventPacket extends Event {
    private final Packet<?> packet;
    private final boolean sending;

    public EventPacket(Packet<?> packet, boolean sending) {
        this.packet = packet;
        this.sending = sending;
    }

    // Пакет
    public Packet<?> getPacket() {
        return packet;
    }
    // Отправка
    public boolean isSending() {
        return sending;
    }
}