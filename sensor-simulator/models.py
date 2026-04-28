from dataclasses import dataclass
from datetime import datetime
import uuid


@dataclass
class SensorData:
    greenhouse_id: str
    collection_time: datetime
    batch_id: str

    @classmethod
    def generate_batch_id(cls):
        return f"batch_{datetime.now().strftime('%Y%m%d_%H%M%S')}_{uuid.uuid4().hex[:8]}"


@dataclass
class TemperatureData(SensorData):
    temperature: float


@dataclass
class AirHumidityData(SensorData):
    air_humidity: float


@dataclass
class SoilMoistureData(SensorData):
    soil_moisture: float


@dataclass
class LightData(SensorData):
    light: float


@dataclass
class OxygenData(SensorData):
    oxygen: float


@dataclass
class CO2Data(SensorData):
    co2: float