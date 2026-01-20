package com.enterprise.knowledge.agent.tool;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

/**
 * 天气查询工具
 * 查询指定城市的天气信息
 * 
 * @author Enterprise AI Team
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeatherTool implements Tool {

    private final RestTemplate restTemplate = new RestTemplate();

    // 可配置的天气 API (这里使用模拟数据，实际可接入真实 API)
    private static final String WEATHER_API_URL = "https://api.weatherapi.com/v1/current.json";
    
    @Override
    public String getName() {
        return "weather_query";
    }

    @Override
    public String getDescription() {
        return "查询指定城市的实时天气信息，包括温度、湿度、天气状况等";
    }

    @Override
    public List<ToolParameter> getParameters() {
        return List.of(
            ToolParameter.builder()
                .name("city")
                .type("string")
                .description("城市名称，如：北京、上海、New York")
                .required(true)
                .build(),
            ToolParameter.builder()
                .name("unit")
                .type("string")
                .description("温度单位：celsius(摄氏度) 或 fahrenheit(华氏度)")
                .required(false)
                .defaultValue("celsius")
                .enumValues(List.of("celsius", "fahrenheit"))
                .build()
        );
    }

    @Override
    public ToolResult execute(Map<String, Object> params) {
        try {
            String city = (String) params.get("city");
            String unit = (String) params.getOrDefault("unit", "celsius");

            if (city == null || city.trim().isEmpty()) {
                return ToolResult.failure("城市名称不能为空");
            }

            log.info("Querying weather for city: {}, unit: {}", city, unit);

            // 获取天气数据 (这里使用模拟数据，实际项目中接入真实 API)
            WeatherData weather = getWeatherData(city, unit);

            // 构建返回结果
            String result = formatWeatherResult(weather, unit);
            
            return ToolResult.builder()
                    .success(true)
                    .data(Map.of(
                        "city", weather.city,
                        "temperature", weather.temperature,
                        "humidity", weather.humidity,
                        "condition", weather.condition,
                        "windSpeed", weather.windSpeed,
                        "unit", unit
                    ))
                    .message(result)
                    .build();

        } catch (Exception e) {
            log.error("Weather query failed: {}", e.getMessage());
            return ToolResult.failure("天气查询失败: " + e.getMessage());
        }
    }

    @Override
    public String getExample() {
        return "查询北京的天气";
    }

    /**
     * 获取天气数据
     * 实际项目中应接入真实的天气 API，如:
     * - OpenWeatherMap
     * - WeatherAPI
     * - 和风天气
     */
    private WeatherData getWeatherData(String city, String unit) {
        // 模拟天气数据 (实际应调用 API)
        // 这里根据城市返回模拟数据，实际项目替换为真实 API 调用
        
        Map<String, WeatherData> mockData = Map.of(
            "北京", new WeatherData("北京", 5, 45, "晴", 12),
            "上海", new WeatherData("上海", 12, 65, "多云", 8),
            "广州", new WeatherData("广州", 20, 70, "阴", 6),
            "深圳", new WeatherData("深圳", 22, 72, "晴", 10),
            "杭州", new WeatherData("杭州", 10, 60, "小雨", 5),
            "成都", new WeatherData("成都", 8, 75, "阴", 3),
            "New York", new WeatherData("New York", 2, 55, "Cloudy", 15),
            "London", new WeatherData("London", 8, 80, "Rainy", 20),
            "Tokyo", new WeatherData("Tokyo", 10, 50, "Sunny", 8)
        );

        WeatherData data = mockData.getOrDefault(city, 
            new WeatherData(city, 15, 50, "晴", 10));

        // 如果需要华氏度，转换温度
        if ("fahrenheit".equals(unit)) {
            data.temperature = (int) (data.temperature * 9.0 / 5 + 32);
        }

        return data;
    }

    /**
     * 格式化天气结果
     */
    private String formatWeatherResult(WeatherData weather, String unit) {
        String tempUnit = "celsius".equals(unit) ? "°C" : "°F";
        
        return String.format(
            "📍 %s 天气信息:\n" +
            "🌡️ 温度: %d%s\n" +
            "💧 湿度: %d%%\n" +
            "☁️ 天气: %s\n" +
            "💨 风速: %d km/h",
            weather.city,
            weather.temperature,
            tempUnit,
            weather.humidity,
            weather.condition,
            weather.windSpeed
        );
    }

    /**
     * 天气数据内部类
     */
    private static class WeatherData {
        String city;
        int temperature;
        int humidity;
        String condition;
        int windSpeed;

        WeatherData(String city, int temperature, int humidity, String condition, int windSpeed) {
            this.city = city;
            this.temperature = temperature;
            this.humidity = humidity;
            this.condition = condition;
            this.windSpeed = windSpeed;
        }
    }
}
