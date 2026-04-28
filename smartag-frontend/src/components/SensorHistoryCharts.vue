<template>
    <div class="history-grids">
        <div v-for="sensor in sensors" :key="sensor.key" class="history-card">
            <h3 class="card-title">{{ sensor.label }}</h3>
            <div :ref="el => sensorRefs[sensor.key] = el" class="chart"></div>
        </div>
    </div>
</template>

<script>
import * as echarts from 'echarts'

export default {
    name: 'SensorHistoryCharts',
    props: {
        greenhouseId: {
            type: Number,
            required: true
        }
    },
    data() {
        return {
            sensors: [
                { key: 'temperature', label: '温度', unit: '℃' },
                { key: 'light', label: '光照', unit: 'lx' },
                { key: 'humidityAir', label: '空气湿度', unit: '%' },
                { key: 'humiditySoil', label: '土壤湿度', unit: '%' },
                { key: 'oxygen', label: '氧气', unit: '%' },
                { key: 'co2', label: '二氧化碳', unit: 'ppm' }
            ],
            rawData: null,
            sensorRefs: {},
            charts: {}
        }
    },
    mounted() {
        window.addEventListener('resize', this.handleResize)
    },
    beforeUnmount() {
        window.removeEventListener('resize', this.handleResize)
    },
    watch: {
        greenhouseId: {
            immediate: true,
            handler(val) {
                if (val) this.fetchHistory()
            }
        }
    },
    methods: {
        handleResize() {
            Object.values(this.charts).forEach(chart => {
                chart && chart.resize()
            })
        },
        async fetchHistory() {
            try {
                const res = await this.$http.get('/api/sensor/history/last15days', {
                    params: { greenhouseId: this.greenhouseId }
                })
                this.rawData = res.data.data
                this.renderCharts()
            } catch (e) {
                console.error('获取传感器历史失败', e)
            }
        },

        renderCharts() {
            this.sensors.forEach(sensor => {
                if (!this.sensorRefs[sensor.key]) return
                let chart = this.charts[sensor.key]
                if (!chart) {
                    chart = echarts.init(this.sensorRefs[sensor.key])
                    this.charts[sensor.key] = chart
                }

                const dates = this.rawData[sensor.key].dailyData.map(d => d.date)
                const values = this.rawData[sensor.key].dailyData.map(d => d.value)

                const option = {
                    tooltip: {
                        trigger: 'axis',
                        formatter: params => {
                            const p = params[0]
                            return `${p.axisValue}<br/>${p.seriesName}: ${p.data}${sensor.unit}`
                        }
                    },
                    xAxis: {
                        type: 'category',
                        data: dates
                    },
                    yAxis: {
                        type: 'value',
                        axisLabel: {
                            formatter: `{value}${sensor.unit}`
                        }
                    },
                    series: [
                        {
                            name: sensor.label,
                            type: 'line',
                            smooth: true,
                            data: values
                        }
                    ]
                }

                chart.setOption(option)
            })

        }
    },
    beforeUnmount() {
        Object.values(this.charts).forEach(chart => chart.dispose())
    }
}
</script>


<style scoped>
.history-grids {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(350px, 1fr)); /* 响应式 */
    gap: 24px;
}

.history-card {
    background: #fff;
    border-radius: 12px;
    padding: 20px;
    box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
    transition: transform 0.3s ease, box-shadow 0.3s ease;
    border: 1px solid #f3f4f6;
}

.history-card:hover {
    transform: translateY(-2px);
    box-shadow: 0 10px 15px -3px rgba(0, 0, 0, 0.1), 0 4px 6px -2px rgba(0, 0, 0, 0.05);
}

.chart {
    width: 100%;
    height: 320px; /* 稍微增加高度 */
}

.card-title {
    text-align: center;
    font-weight: 600;
    margin-bottom: 16px;
    color: #374151;
    font-size: 16px;
}
</style>
