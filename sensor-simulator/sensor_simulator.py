import time
import random
import requests
import json
from datetime import datetime
from config import Config

class SensorSimulator:
    def __init__(self):
        self.simulation_config = Config.SIMULATION_CONFIG
        # Java后端插入接口地址
        self.api_url = "http://localhost:8080/api/sensor/insert"
        
        # 配置文件键名到后端sensorType的映射
        self.type_mapping = {
            'temperature_range': 'greenhouse_temperature',
            'air_humidity_range': 'greenhouse_humidity_air',
            'soil_moisture_range': 'greenhouse_humidity_soil',
            'light_range': 'greenhouse_light',
            'oxygen_range': 'greenhouse_oxygen',
            'co2_range': 'greenhouse_co2'
        }

    def generate_random_value(self, value_range):
        """生成指定范围内的随机浮点数"""
        return round(random.uniform(value_range[0], value_range[1]), 2)

    def send_data(self, greenhouse_id, sensor_type, value, collection_time):
        """发送单条传感器数据到Java后端"""
        payload = {
            "greenhouseId": int(greenhouse_id),
            "sensorType": sensor_type,
            "data": value,
            "collectionTime": collection_time
        }
        
        try:
            # 发送POST请求
            response = requests.post(self.api_url, json=payload)
            
            if response.status_code == 200:
                result = response.json()
                if result.get('code') == 1: # 假设后端Result.success()返回code=1，或者根据实际Result结构调整
                    return True
                else:
                    print(f"后端返回错误: {result.get('msg')}")
                    return False
            else:
                print(f"HTTP错误 {response.status_code}: {response.text}")
                return False
                
        except requests.exceptions.RequestException as e:
            print(f"连接失败: {e}")
            return False

    def simulate_one_round(self):
        """执行一轮模拟数据插入"""
        current_time = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
        print(f"[{current_time}] 开始生成数据...")
        
        for gh_id in self.simulation_config['greenhouses']:
            print(f"  > 处理大棚 {gh_id}: ", end='', flush=True)
            success_count = 0
            
            for config_key, sensor_type in self.type_mapping.items():
                if config_key in self.simulation_config:
                    # 生成随机值
                    value = self.generate_random_value(self.simulation_config[config_key])
                    
                    # 发送请求
                    if self.send_data(gh_id, sensor_type, value, current_time):
                        success_count += 1
            
            print(f"成功插入 {success_count}/6 条数据")

    def run(self):
        """运行模拟器主循环"""
        print("传感器数据模拟器启动 (API模式)")
        print(f"目标接口: {self.api_url}")
        print("按 Ctrl+C 停止")
        
        try:
            while True:
                self.simulate_one_round()
                # 等待配置的间隔时间
                time.sleep(self.simulation_config['interval_seconds'])
                
        except KeyboardInterrupt:
            print("\n模拟器停止运行")
        except Exception as e:
            print(f"\n发生未捕获异常: {e}")

if __name__ == "__main__":
    simulator = SensorSimulator()
    simulator.run()
