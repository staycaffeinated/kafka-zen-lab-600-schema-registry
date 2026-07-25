package zen.kafka.infrastructure.config;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ExecutorConfiguration {

    private final int threadPoolSize;

    public ExecutorConfiguration(@Value("${application.executor.threadPoolSize:5}") int threadPoolSize) {
        this.threadPoolSize = threadPoolSize;
    }

    @Bean(destroyMethod = "shutdownNow")
    public ScheduledExecutorService executorService() {
        return Executors.newScheduledThreadPool(threadPoolSize);
    }
}
