package com.zb.kl.test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zb.kl.TestApplication;
import com.zb.kl.kldtmetadata.a2a.domain.entity.AgentCard;
import lombok.extern.slf4j.Slf4j;

/**
 * @date 2024/11/11 16:01
 * @author chenghuikang
 * @version 1.0
 * @description
 **/

@Slf4j
public class MainTest extends TestApplication {
    static String s = """
            {
              "capabilities": {
                "streaming": true
              },
              "defaultInputModes": [
                "text"
              ],
              "defaultOutputModes": [
                "text"
              ],
              "description": "基于自然语言的Excel文件数据分析 Agent。",
              "name": "Excel Analysis",
              "preferredTransport": "JSONRPC",
              "protocolVersion": "0.3.0",
              "skills": [
                {
                  "description": "基于自然语言的Excel文件数据分析 Agent。可对Excel文件数据进行统计、趋势分析、指标计算。",
                  "examples": [
                    "分析 file://mnt/商品销售明细.xlsx 各地区的销售额和利润，需要显示地区名称、总销售额、总利润以及平均利润率（利润/销售额）?",
                    "file://mnt/sales.xlsx Show monthly sales trend for the last 2 years, including year-month, total orders and average order value?"
                  ],
                  "id": "excel analysis",
                  "inputModes": [
                    "text/plain"
                  ],
                  "name": "excel analysis",
                  "outputModes": [
                    "text/plain"
                  ],
                  "tags": [
                    "excel",
                    "analysis"
                  ]
                }
              ],
              "supportsAuthenticatedExtendedCard": true,
              "url": "http://localhost:5671/da2a",
              "version": "1.0.0"
            }
            """;

    public static void main(String[] args) throws Exception {
        AgentCard agentCard = new ObjectMapper().readValue(s, AgentCard.class);
        System.out.println(agentCard);
    }

}
