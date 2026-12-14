/*
 * Copyright (C) 2026 Aether Eldridge <https://github.com/AetherEldridge>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

/// ## 不优先使用 Mixin 提示
///
/// 如果一个功能有多个实现方式，则优先考虑不与 Mixin 相关的功能。除非：
/// - 只能通过 Mixin 实现；
/// - 不通过 Mixin 实现会使得代码逻辑不直观；
/// - 不通过 Mixin 实现会难以维护；
/// - 通过 Mixin 实现反而更加稳定（？）。
package studio.mnohrato.realcelestialpositions.mixin;