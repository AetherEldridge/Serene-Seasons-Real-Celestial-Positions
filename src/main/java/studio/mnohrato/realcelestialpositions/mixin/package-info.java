/// ## 不优先使用 Mixin 提示
///
/// 如果一个功能有多个实现方式，则优先考虑不与 Mixin 相关的功能。除非：
/// - 只能通过 Mixin 实现；
/// - 不通过 Mixin 实现会使得代码逻辑不直观；
/// - 不通过 Mixin 实现会难以维护；
/// - 通过 Mixin 实现反而更加稳定（？）。
package studio.mnohrato.realcelestialpositions.mixin;