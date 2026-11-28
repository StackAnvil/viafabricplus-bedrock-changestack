/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.viaversion.viafabricplus.bedrock.screen.container;

/**
 * The receiver's real menu lifetime and content-order state, independently testable without a
 * renderer.
 */
final class NativeContainerPresentationController<C, M, P> {
    private final NativeContainerSession<C, M> session = new NativeContainerSession<>();
    private NativeContainerPending<C, M, P> pending;
    private C owner;
    private C contentOwner;
    private M contentMenu;

    void begin(final C owner) {
        if (owner == null) throw new IllegalArgumentException("Native play session is required");
        if (this.owner == owner) return;
        this.clear();
        this.owner = owner;
    }

    boolean claim(
            final C owner,
            final M menu,
            final int currentMenuId,
            final int messageMenuId,
            final long sequence) {
        if (owner == null || this.owner != owner) return false;
        final boolean accepted =
                this.session.accept(owner, menu, currentMenuId, messageMenuId, sequence);
        if (accepted) this.pending = null;
        return accepted;
    }

    P offer(
            final C owner,
            final M menu,
            final int menuId,
            final long sequence,
            final boolean awaitingContents,
            final long now,
            final P presentation) {
        if (!this.current(owner, menu, menuId) || this.session.sequence() != sequence)
            return null;
        if (awaitingContents && (this.contentOwner != owner || this.contentMenu != menu)) {
            this.pending =
                    new NativeContainerPending<>(owner, menu, menuId, sequence, now, presentation);
            return null;
        }
        return presentation;
    }

    /** Whether the current menu's presentation still waits for contents, within the given number of ticks. */
    boolean awaiting(final C owner, final M menu, final int menuId, final long now, final long limit) {
        return this.pending != null
                && this.current(owner, menu, menuId)
                && this.pending.awaiting(owner, menu, menuId, this.session.sequence(), now, limit);
    }

    P contents(final C owner, final M menu, final int menuId, final long now) {
        if (owner == null || this.owner != owner || menu == null) return null;
        this.contentOwner = owner;
        this.contentMenu = menu;
        if (this.pending == null) return null;
        final P result = this.pending.contents(owner, menu, menuId, this.session.sequence(), now);
        this.pending = null;
        return this.current(owner, menu, menuId) ? result : null;
    }

    void tick(final C owner, final M menu, final int menuId, final long now) {
        if (this.owner != owner) return;
        if (this.pending != null
                && (!this.current(owner, menu, menuId)
                        || !this.pending.current(
                                owner, menu, menuId, this.session.sequence(), now)))
            this.pending = null;
        if (this.contentMenu != menu || this.contentOwner != owner) {
            this.contentOwner = null;
            this.contentMenu = null;
        }
    }

    boolean current(final C owner, final M menu, final int menuId) {
        return owner != null && this.owner == owner && this.session.current(owner, menu, menuId);
    }

    void clear(final C owner) {
        if (this.owner == owner) this.clear();
    }

    void clear() {
        this.owner = null;
        this.session.clear();
        this.pending = null;
        this.contentOwner = null;
        this.contentMenu = null;
    }
}
