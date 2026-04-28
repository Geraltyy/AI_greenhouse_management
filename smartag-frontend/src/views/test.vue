<template>
    <div id="app">
        <div class="app-container">
            <div class="header">
                <div class="welcome-words">欢迎您，</div>
            </div>
            
            <h1>植物大棚监测系统</h1>

            <div class="card-container">
                <!-- 氧气浓度卡片 -->
                <PercentageCard :percentage="oxygenPercentage" date="2023-11-15" time="20:12:43" gas-type="氧气浓度" unit="%"
                    @card-click="handleOxygenClick" />

                <!-- 二氧化碳浓度卡片 -->
                <PercentageCard :percentage="co2Percentage" date="2023-11-15" time="20:12:43" gas-type="二氧化碳浓度" unit="%"
                    @card-click="handleCo2Click" />

            </div>
        </div>
    </div>
</template>

<script>
import PercentageCard from '../components/PercentageCard.vue';

export default {
    name: 'App',
    components: {
        PercentageCard
    },

    data() {
        return {
            oxygenPercentage: 20.5, //  氧气浓度
            co2Percentage: 0.12,    //  CO2浓度 (1200ppm)
            customThresholds: [
                { max: 20, cardColor: '#1890ff', ringColor: '#40a9ff', label: '低温' },
                { max: 25, cardColor: '#52c41a', ringColor: '#73d13d', label: '适宜' },
                { max: 30, cardColor: '#faad14', ringColor: '#ffc53d', label: '偏高' },
                { max: 100, cardColor: '#ff4d4f', ringColor: '#ff7875', label: '高温' }
            ]
        };
    },
    methods: {
        handleOxygenClick(percentage) {
            console.log('氧气浓度:', percentage);
        },
        handleCo2Click(percentage) {
            console.log('CO2浓度:', percentage);
        }
    }
};
</script>

<style scoped>
.app-container {
    height: 100vh;
    width: 100vw;
    background-image: url('../assets/img/greenhouse.webp');/* 使用webp文件 */
    background-size: cover;
    background-position: center;
    background-repeat: no-repeat;
    background-attachment: fixed;/* 固定背景 */
    display: flex;
    align-items: center;
    justify-content: center;
}

.app-container h1 {
    text-align: center;
    margin-bottom: 30px;
    color: #333;
}

.card-container {
    display: flex;
    flex-wrap: wrap;
    gap: 20px;
    justify-content: center;
}
</style>