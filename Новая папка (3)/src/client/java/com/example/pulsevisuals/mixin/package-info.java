/**
 * Миксины. Пока пусто — намеренно.
 *
 * Политика (для совместимости с Lunar Client / Sodium / Iris / Noxesium):
 *  1. Сначала ищем публичный Fabric API event; миксин — крайняя мера.
 *  2. Только @Inject по стандартным injection points (HEAD/TAIL/INVOKE),
 *     никаких @Overwrite и @Redirect.
 *  3. priority выставляем > 1000 (default), чтобы уступать встроенным
 *     модам лаунчеров, и require = 1 c graceful-fallback там, где можно.
 *  4. Не трогаем классы, которые агрессивно патчит Sodium
 *     (chunk rendering pipeline) и Iris (шейдерный pipeline).
 */
package com.example.pulsevisuals.mixin;
