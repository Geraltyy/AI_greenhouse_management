import os
from datetime import datetime

class Config:
    # 数据库配置
    DB_CONFIG = {
        'host': 'localhost',
        'port': 3306,
        'user': 'root',
        'password': '352537268975yy',
        'database': 'greenhouse_management'
    }

    # 模拟参数配置
    SIMULATION_CONFIG = {
        'greenhouses': ['1', '2', '3'],  # 大棚编号
        'interval_seconds': 5,  # 采集间隔（秒）

        # 各传感器数值范围（根据实际植物生长环境）
        'temperature_range': (18.0, 28.0),  # 温度℃
        'air_humidity_range': (50.0, 80.0),  # 空气湿度%
        'soil_moisture_range': (30.0, 60.0),  # 土壤湿度%
        'light_range': (2500, 4000),  # 光照强度 lux
        'oxygen_range': (19.5, 21.5),  # 氧气浓度%
        'co2_range': (400, 3000)  # CO2浓度ppm
    }