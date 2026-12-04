<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { Wheel } from 'spin-wheel';

const props = defineProps({ prizes: { type: Array, required: true }, noPrizeProbability: { type: Number, required: true } });
const container = ref(null);
let wheel;
const batchAnimation = ref(false);
const colors = ['#f2bd68', '#89cfc1', '#e9918e', '#dce2e8'];

function updateWheel() {
  if (!wheel) return;
  const items = props.prizes.map(prize => ({ label: prize.name, weight: prize.weight }));
  if (props.noPrizeProbability > 0) items.push({ label: '銘謝惠顧', weight: props.noPrizeProbability });
  if (!items.length) return;
  const previousRotation = wheel.rotation;
  wheel.init({ items, isInteractive: false, itemBackgroundColors: colors,
    itemLabelColors: ['#283348'], itemLabelRadius: 0.78, itemLabelRadiusMax: 0.98,
    lineColor: '#fff', lineWidth: 2, borderWidth: 3, borderColor: '#decaa7' });
  wheel.rotation = previousRotation;
}

onMounted(() => { wheel = new Wheel(container.value); updateWheel(); });
watch(() => [props.prizes, props.noPrizeProbability], updateWheel);
onBeforeUnmount(() => wheel?.remove());

async function spin(results) {
  batchAnimation.value = results.length > 1;
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const duration = reduced ? 0 : 3000;
  await nextTick();
  if (batchAnimation.value) {
    // 批次的轉盤只表達一次處理，彙整清單才是各獎項的結果。
    wheel.spinTo(wheel.rotation + 1440, duration);
  } else {
    const result = results[0];
    let index = props.prizes.findIndex(prize => prize.id === result.prizeId);
    if (!result.won) {
      index = props.noPrizeProbability > 0 ? props.prizes.length : props.prizes.findIndex(prize => prize.stock <= 0);
    }
    wheel.spinToItem(index < 0 ? 0 : index, duration, true, 3, 1);
  }
  if (duration) await new Promise(resolve => window.setTimeout(resolve, duration + 80));
}
defineExpose({ spin });
</script>

<template>
  <div class="wheel-wrapper"><div v-if="!batchAnimation" class="wheel-pointer">▼</div><div ref="container" class="wheel-canvas"></div></div>
</template>

<style scoped>
.wheel-wrapper{position:relative;width:min(100%,350px);aspect-ratio:1}.wheel-canvas{width:100%;height:100%}.wheel-pointer{position:absolute;top:-8px;left:50%;transform:translateX(-50%);z-index:1;font-size:30px;color:#654d37;line-height:1}
</style>
