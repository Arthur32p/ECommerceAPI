package io.github.arthur32p.ECommerceAPI.pagamento.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StripeConfig {
    @Value("${stripe.api-key}")
    private String apiKey;

    @PostConstruct
    public void init(){
        Stripe.apiKey = this.apiKey;
    }
}
