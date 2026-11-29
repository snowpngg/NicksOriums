package dev.randomnick;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Consulta a API pública da Mojang para saber se um nome pertence a uma conta original. */
public final class MojangClient {

    public enum Status { EXISTS, MISSING, RATE_LIMITED, ERROR }

    public record Result(Status status, String name) {
        static Result of(Status status) {
            return new Result(status, null);
        }
    }

    private static final String LOOKUP_URL = "https://api.minecraftservices.com/minecraft/profile/lookup/name/";

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public Result lookup(String candidate) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(LOOKUP_URL + candidate))
                    .timeout(Duration.ofSeconds(6))
                    .header("User-Agent", "RandomNick/1.0")
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            int code = response.statusCode();
            if (code == 200) {
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                if (json.has("name")) {
                    return new Result(Status.EXISTS, json.get("name").getAsString());
                }
                return Result.of(Status.ERROR);
            }
            if (code == 404 || code == 204) {
                return Result.of(Status.MISSING);
            }
            if (code == 429) {
                return Result.of(Status.RATE_LIMITED);
            }
            return Result.of(Status.ERROR);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.of(Status.ERROR);
        } catch (Exception e) {
            return Result.of(Status.ERROR);
        }
    }
}
