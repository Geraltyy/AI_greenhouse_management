<template>
  <div class="growth-wrapper">
    <!-- 上方卡片：当前阶段 -->
    <div class="stage-card current-stage">
      <div class="card-title">当前作物：{{ stageInfo.cropName || '未种植' }}</div>
      <div class="card-body">
        <div class="label">当前阶段</div>
        <div class="value">{{ stageInfo.currentStage || '加载中...' }}</div>
      </div>
    </div>

    <!-- 下方卡片：下一阶段 -->
    <div class="stage-card next-stage">
      <div class="card-body">
        <div class="label">下一阶段</div>
        <div class="value">{{ stageInfo.nextStage || '--' }}</div>
        <div class="sub-text" v-if="stageInfo.hasCrop && stageInfo.daysToNext > 0">
          距离 {{ stageInfo.daysToNext }} 天
        </div>
        <div class="sub-text" v-else-if="!stageInfo.hasCrop">
          暂无种植
        </div>
      </div>
    </div>
  </div>
</template>

<script>
export default {
  name: "GrowthStageCard",
  props: {
    greenhouseId: {
      type: Number,
      required: true
    }
  },
  data() {
    return {
      stageInfo: {
        cropName: '', // 新增字段
        currentStage: '',
        nextStage: '',
        daysToNext: 0,
        hasCrop: false
      }
    };
  },
  watch: {
    greenhouseId: {
      immediate: true,
      handler(val) {
        if (val) {
          this.fetchGrowthStage();
        }
      }
    }
  },
  methods: {
    async fetchGrowthStage() {
      try {
        const res = await this.$http.get('/api/greenhouse/growth_stage', {
          params: { greenhouseId: this.greenhouseId }
        });
        if (res.data.code === 1) {
          this.stageInfo = res.data.data;
        }
      } catch (e) {
        console.error("获取生长阶段失败", e);
        this.stageInfo = { cropName: '', currentStage: '获取失败', nextStage: '', daysToNext: 0, hasCrop: false };
      }
    }
  }
};
</script>

<style scoped>
.growth-wrapper {
  display: flex;
  flex-direction: column;
  gap: 24px;
  /* 确保在 flex 布局中不被压缩太小 */
  min-width: 220px;
}

.stage-card {
  width: 100%; /* 自适应宽度 */
  height: 220px; /* 统一高度 */
  border-radius: 16px;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px;
  box-sizing: border-box;
  color: white;
  text-align: center;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.stage-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.15), 0 4px 6px -2px rgba(0, 0, 0, 0.1);
}

.current-stage {
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%); /* 更现代的蓝色 */
}

.next-stage {
  background: linear-gradient(135deg, #8b5cf6 0%, #7c3aed 100%); /* 更现代的紫色 */
}

.card-title {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 20px;
  opacity: 0.95;
  letter-spacing: 0.5px;
}

.card-body {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.label {
  font-size: 14px;
  opacity: 0.85;
  letter-spacing: 1px;
}

.value {
  font-size: 28px;
  font-weight: 800;
  text-shadow: 0 2px 4px rgba(0,0,0,0.1);
}

.sub-text {
  font-size: 14px;
  opacity: 0.9;
  margin-top: 8px;
  background: rgba(255, 255, 255, 0.2);
  padding: 4px 12px;
  border-radius: 20px;
}
</style>

