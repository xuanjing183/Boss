package com.example.jobscout;

import java.util.Arrays;

/** Default profile transcribed from SCOUT_DEFAULTS in the userscript. */
public final class Defaults {
    public static Screening.Config create() {
        Screening.Config c = new Screening.Config();
        c.directions.addAll(Arrays.asList("应用","开发","研发","软件","java","python","算法","后端","全栈","agent","大模型","AI","智能体","vibe coding"));
        c.cardExclusions.addAll(Arrays.asList("2027届","2026届","27届","26届","985","211","硕士","博士","C++","算法研究","纯前端","硬件","嵌入式","测试岗","软件测试","测试开发","运营","内容","运维","网安","网络安全","数据","分析","FDE","安全","产品经理","管理","前端","设计","招聘"));
        c.detailExclusions.addAll(c.cardExclusions);
        c.hrStatuses.addAll(Arrays.asList("在线","刚刚活跃","今日活跃"));
        add(c,1,"Spring Cloud","Nacos","OpenFeign","Sentinel","Seata","Gateway","网关","SpringCloud");
        add(c,1,"微服务","分布式"); add(c,1,"Redis","分布式缓存","分布式锁","缓存");
        add(c,1,"RabbitMQ","MQ","消息队列","延迟消息"); add(c,1,"MySQL","关系型数据库");
        add(c,1,"Elasticsearch","全文检索","搜索引擎"); add(c,1,"MyBatis","MyBatisPlus");
        add(c,2,"Java","Spring Boot","SpringBoot","JWT","Spring Security","Spring MVC","SpringMVC");
        add(c,1,"IoT","物联网","设备接入","华为云","IoTDA"); add(c,1,"Docker","容器");
        add(c,2,"大模型","LLM","LLMs","Prompt","提示词","提示工程","大语言模型","AIGC","生成式AI");
        add(c,2,"Agent","智能体","AI Agent","AI Agents","Agentic","Function Calling","Tool Calling","MCP","工具调用");
        add(c,2,"检索增强","RAG","知识库问答","检索增强生成"); add(c,2,"LangChain","LangGraph");
        add(c,2,"Embedding","向量","Embeddings"); add(c,1,"重排","rerank","reranking","RRF","cross-encoder","cross encoder","交叉编码","BM25");
        add(c,1,"Python","FastAPI","SSE"); add(c,1,"多线程","线程池","并发","JUC"); add(c,1,"定时任务","Quartz","Scheduled");
        return c;
    }
    private static void add(Screening.Config c, int weight, String... words) { c.keywords.add(new Screening.Keyword(weight, words)); }
}
