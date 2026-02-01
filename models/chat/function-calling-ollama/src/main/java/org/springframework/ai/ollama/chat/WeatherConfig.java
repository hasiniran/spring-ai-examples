package org.springframework.ai.ollama.chat;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Description;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.function.Function;


@Configuration
public class WeatherConfig {

    private final RestClient weatherClient = RestClient.create("https://api.open-meteo.com/v1");
    private final RestClient geoClient = RestClient.create("https://geocoding-api.open-meteo.com/v1");

    // 1. The @Bean name is what the AI uses to find the tool
    @Bean
    // 2. The @Description is CRUCIAL. The LLM reads this to decide IF it should call the tool.
    @Description("Get the current weather for a specific city")
    public Function<WeatherRequest, WeatherResponse> weatherFunction(){
        return request -> {

            // 3. This is your business logic
            try{

            System.out.println("SRE Trace: Geocoding city" + request.city());
            var geoResponse = geoClient
                    .get()
                    .uri("/search?name={name}&count=1&language=en&format=json",  request.city())
                    .retrieve()
                    .body(GeoResponse.class);

            if(geoResponse == null || geoResponse.results == null || geoResponse.results.isEmpty()){
                throw new RuntimeException("Geocoding city not found");
            }

            var location = geoResponse.results.get(0);
            double lat = location.lattitude();
            double lon = location.longitude();

            System.out.println("SRE Trace: Fetching weather data for " + lat + " " + lon);
            return weatherClient.get()
                    .uri("/forecast?latitude={lat}&longitude={lon}&current=temperature_2m", lat, lon)
                    .retrieve()
                    .body(WeatherResponse.class);
            }catch (Exception e){
                System.err.println("SRE ERROR: "+ e.getMessage());
                return new WeatherResponse(new WeatherResponse.Current(0.0, "Error: " + e.getMessage()));
            }

        };
    }


//    4. Records are perfect for AI Tools because they are immutable and clean
    /**
     * The AI uses this record to structure the arguments for the tool call.
     */
    public record WeatherRequest(@JsonPropertyDescription("The name of the city, e.g. Atlanta, GA")
                                 String city) {}
    /**
     * This record is sent back to the AI with the real-time data.
     */
    public record WeatherResponse(Current current) {
        public record Current(double temperature_2m, String time) {}
    }

    public record GeoResponse(List<Result> results){
        public record Result(double lattitude, double longitude, String city ){}
    }

}
