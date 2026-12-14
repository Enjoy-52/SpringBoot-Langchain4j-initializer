package com.example.demo.service;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * @File ToolService
 * @Package com.example.demo.service
 * @Description TODO
 * @Author CodeCaptain
 * @Email code_captain@163.com
 * @Date 2026/11/27 11:45
 */
@Service
public class ToolsService {

    @Value("${baidu.map.ak:}")
    private String baiduMapAk;

    @Tool("上海有多少个名字")
    public Integer shanghaiNameCount(
            @P("地区") String location,
            // 告诉AI需要提取的信息
            @P("姓名") String name) {
        // todo...
        System.out.println(name);
        System.out.println(location);

        return 10;
    }

    @Tool("退票")
    public String cancelBooking(
            @P("车次") String bookingNumber,
            @P("姓名") String name) {
        // todo... 退票的业务方法调用
        System.out.println(name);
        System.out.println(bookingNumber);

        return "退票成功";
    }

    /**
     * 使用百度地图 IP 定位 API 查询 IP 地址的地理位置信息。
     * 如果不传 ip（或传空字符串），则查询当前请求端的公网 IP 地理位置。
     *
     * @param ip 要查询的 IP 地址，可选，不填则查询当前公网 IP
     * @return 百度地图返回的 JSON 格式位置信息（包含国家、省、市、区、经纬度等）
     */
    @Tool("查询 IP 地址的地理位置信息（百度地图）")
    public String queryIpLocation(
            @P("IP地址，可选，不填则查询当前公网 IP") String ip) {
        if (baiduMapAk == null || baiduMapAk.isEmpty() || "你的百度地图AK".equals(baiduMapAk)) {
            return "错误：未配置百度地图 AK，请在 application.yml 或 .env 中设置 baidu.map.ak / BAIDU_MAP_AK";
        }

        try {
            StringBuilder urlBuilder = new StringBuilder("http://api.map.baidu.com/location/ip");
            urlBuilder.append("?ak=").append(URLEncoder.encode(baiduMapAk, StandardCharsets.UTF_8));
            urlBuilder.append("&coords=bd09ll");
            if (ip != null && !ip.trim().isEmpty()) {
                urlBuilder.append("&ip=").append(URLEncoder.encode(ip.trim(), StandardCharsets.UTF_8));
            }

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(urlBuilder.toString()))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            return response.body();
        } catch (Exception e) {
            return "查询 IP 位置失败：" + e.getMessage();
        }
    }
}
