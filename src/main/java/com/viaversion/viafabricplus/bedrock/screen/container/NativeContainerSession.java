/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/ViaVersionAddons/viafabricplus-bedrock
 * Copyright (C) 2021-2026 the original authors
 *                         - Florian Reuth <git@florianreuth.de>
 *                         - RK_01/RaphiMC
 * Copyright (C) 2023-2026 ViaVersion and contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.viaversion.viafabricplus.bedrock.screen.container;

/** Presentation authority is tied to an existing connection and menu object, never only its reusable number. */
final class NativeContainerSession<C, M> {
    private C connection;
    private long sequence = -1;
    private M menu;
    private int menuId = -1;

    boolean accept(final C connection, final M menu, final int currentMenuId,
                   final int messageMenuId, final long sequence) {
        if (connection == null || menu == null || currentMenuId != messageMenuId || sequence < 0) return false;
        if (this.connection != connection) this.clear();
        if (sequence <= this.sequence) return false;
        this.connection = connection;
        this.menu = menu;
        this.menuId = currentMenuId;
        this.sequence = sequence;
        return true;
    }

    boolean current(final C connection, final M menu, final int menuId) {
        return this.connection == connection && this.menu == menu && this.menuId == menuId;
    }

    long sequence() {
        return this.sequence;
    }

    void close() { this.menu = null; this.menuId = -1; }
    void clear() { this.close(); this.connection = null; this.sequence = -1; }
}
