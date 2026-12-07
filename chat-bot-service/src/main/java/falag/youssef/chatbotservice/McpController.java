package falag.youssef.chatbotservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** MCP endpoint exposing read-only tools, plus the conversational API. */
@RestController
public class McpController {
    private final RestClient http;
    private final String queryBaseUrl;
    private final String openAiUrl;
    private final String openAiModel;
    private final String openAiApiKey;
    private final String mcpUrl;

    public McpController(@Value("${app.query-base-url}") String queryBaseUrl,
                         @Value("${app.openai.responses-url}") String openAiUrl,
                         @Value("${app.openai.model}") String openAiModel,
                         @Value("${app.openai.api-key:}") String openAiApiKey,
                         @Value("${app.mcp-url}") String mcpUrl) {
        this.http = RestClient.builder().build();
        this.queryBaseUrl = queryBaseUrl;
        this.openAiUrl = openAiUrl;
        this.openAiModel = openAiModel;
        this.openAiApiKey = openAiApiKey;
        this.mcpUrl = mcpUrl;
    }

    @PostMapping(value = "/mcp", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> handle(@RequestBody Map<String, Object> request) {
        String method = String.valueOf(request.getOrDefault("method", ""));
        Object id = request.getOrDefault("id", "");
        if (method.startsWith("notifications/")) return Map.of();
        Map<?, ?> params = request.get("params") instanceof Map<?, ?> map ? map : Map.of();
        Object result = switch (method) {
            case "initialize" -> Map.of("protocolVersion", params.containsKey("protocolVersion") ? params.get("protocolVersion") : "2025-03-26",
                    "capabilities", Map.of("tools", Map.of()),
                    "serverInfo", Map.of("name", "banking-query-assistant", "version", "1.0.0"));
            case "ping" -> Map.of();
            case "tools/list" -> Map.of("tools", List.of(
                    Map.of("name", "list_beneficiaries", "description", "Consulter la liste des bénéficiaires",
                            "inputSchema", Map.of("type", "object", "properties", Map.of())),
                    Map.of("name", "list_transfers", "description", "Consulter les virements, éventuellement filtrés par bénéficiaire",
                            "inputSchema", Map.of("type", "object", "properties", Map.of("beneficiaryId", Map.of("type", "string"))))));
            case "tools/call" -> callTool(String.valueOf(params.containsKey("name") ? params.get("name") : ""),
                    params.get("arguments") instanceof Map<?, ?> args ? args : Map.of());
            default -> null;
        };
        if (result == null) return Map.of("jsonrpc", "2.0", "id", id,
                "error", Map.of("code", -32601, "message", "Méthode MCP inconnue: " + method));
        return Map.of("jsonrpc", "2.0", "id", id, "result", result);
    }

    @PostMapping(value = "/api/chat", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> chat(@RequestBody Map<String, String> body) {
        String prompt = body.getOrDefault("message", "").trim();
        if (prompt.isBlank()) return Map.of("answer", "Saisissez une question sur vos bénéficiaires ou vos virements.");
        if (openAiApiKey.isBlank()) throw new IllegalStateException("OPENAI_API_KEY n'est pas configurée.");

        Map<String, Object> response = requestOpenAi(Map.of(
                "model", openAiModel,
                "instructions", "Tu es un assistant bancaire francophone. Pour répondre sur les bénéficiaires ou virements, utilise uniquement les outils MCP de consultation. Ne prétends jamais avoir consulté des données si l'outil a échoué. Ne réalise aucune opération d'écriture.",
                "input", prompt,
                "tools", openAiTools(),
                "tool_choice", toolChoice(prompt)));

        for (int attempt = 0; attempt < 3; attempt++) {
            List<Map<String, Object>> functionCalls = functionCalls(response);
            if (functionCalls.isEmpty()) return Map.of("answer", answerText(response, "Je n'ai pas pu formuler de réponse."));
            List<Map<String, Object>> outputs = new ArrayList<>();
            for (Map<String, Object> functionCall : functionCalls) {
                String name = String.valueOf(functionCall.get("name"));
                Map<String, Object> args = parseArguments(functionCall.get("arguments"));
                Object mcpResult = callMcpTool(name, args);
                outputs.add(Map.of("type", "function_call_output", "call_id", functionCall.get("call_id"),
                        "output", toJson(mcpResult)));
            }
            Object responseId = response.get("id");
            if (responseId == null) throw new IllegalStateException("La réponse OpenAI ne contient pas d'identifiant de suivi.");
            response = requestOpenAi(Map.of("model", openAiModel, "previous_response_id", responseId,
                    "input", outputs, "tools", openAiTools()));
        }
        return Map.of("answer", answerText(response, "La réponse a dépassé le nombre d'étapes autorisé."));
    }

    private Object toolChoice(String prompt) {
        String text = prompt.toLowerCase(java.util.Locale.ROOT);
        if (text.contains("bénéfic") || text.contains("benefic") || text.contains("beneficiar"))
            return Map.of("type", "function", "name", "list_beneficiaries");
        if (text.contains("virement") || text.contains("transfert") || text.contains("transfer"))
            return Map.of("type", "function", "name", "list_transfers");
        return "auto";
    }

    private String answerText(Map<String, Object> response, String fallback) {
        Object direct = response.get("output_text");
        if (direct instanceof String text && !text.isBlank()) return text;
        Object output = response.get("output");
        if (output instanceof List<?> items) {
            StringBuilder text = new StringBuilder();
            for (Object item : items) {
                if (!(item instanceof Map<?, ?> message) || !(message.get("content") instanceof List<?> content)) continue;
                for (Object part : content) {
                    if (part instanceof Map<?, ?> block && block.get("text") instanceof String value) {
                        if (!text.isEmpty()) text.append('\n');
                        text.append(value);
                    }
                }
            }
            if (!text.isEmpty()) return text.toString();
        }
        return fallback;
    }

    private List<Map<String, Object>> openAiTools() {
        return List.of(
                Map.of("type", "function", "name", "list_beneficiaries", "description", "Consulter les bénéficiaires via MCP",
                        "parameters", Map.of("type", "object", "properties", Map.of(), "additionalProperties", false)),
                Map.of("type", "function", "name", "list_transfers", "description", "Consulter les virements via MCP, éventuellement filtrés par bénéficiaire",
                        "parameters", Map.of("type", "object", "properties", Map.of("beneficiaryId", Map.of("type", "string")),
                                "required", List.of(), "additionalProperties", false)));
    }

    private Map<String, Object> requestOpenAi(Map<String, Object> payload) {
        Map<?, ?> result = http.post().uri(openAiUrl).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + openAiApiKey).body(payload)
                .retrieve().body(Map.class);
        if (result == null) throw new IllegalStateException("OpenAI a retourné une réponse vide.");
        return stringMap(result);
    }

    private List<Map<String, Object>> functionCalls(Map<String, Object> response) {
        Object output = response.get("output");
        if (!(output instanceof List<?> items)) return List.of();
        List<Map<String, Object>> calls = new ArrayList<>();
        for (Object item : items) {
            if (item instanceof Map<?, ?> map && "function_call".equals(map.get("type"))) calls.add(stringMap(map));
        }
        return calls;
    }

    private Map<String, Object> parseArguments(Object raw) {
        if (!(raw instanceof String json) || json.isBlank()) return Map.of();
        java.util.regex.Matcher beneficiary = java.util.regex.Pattern
                .compile("\"beneficiaryId\"\\s*:\\s*\"([^\"]*)\"")
                .matcher(json);
        if (!beneficiary.find()) return Map.of();
        return Map.of("beneficiaryId", beneficiary.group(1));
    }

    private Object callMcpTool(String name, Map<String, Object> arguments) {
        Map<String, Object> params = Map.of("name", name, "arguments", arguments);
        Map<?, ?> reply = http.post().uri(mcpUrl).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("jsonrpc", "2.0", "id", "openai-tool-call", "method", "tools/call", "params", params))
                .retrieve().body(Map.class);
        return reply == null ? Map.of("isError", true, "message", "Réponse MCP vide") : reply.get("result");
    }

    private Object callTool(String name, Map<?, ?> args) {
        String path;
        if ("list_beneficiaries".equals(name)) path = "/api/beneficiaries/queries/all";
        else if ("list_transfers".equals(name)) {
            String beneficiary = String.valueOf(args.containsKey("beneficiaryId") ? args.get("beneficiaryId") : "");
            path = beneficiary.isBlank() ? "/api/transfers/queries/all" : "/api/transfers/queries/beneficiary/" + beneficiary;
        } else return Map.of("isError", true, "content", List.of(Map.of("type", "text", "text", "Outil inconnu")));
        try {
            Object data = http.get().uri(queryBaseUrl + path).retrieve().body(Object.class);
            return Map.of("content", List.of(Map.of("type", "text", "text", String.valueOf(data))),
                    "structuredContent", Map.of("data", data == null ? "" : data), "isError", false);
        } catch (Exception e) {
            return Map.of("isError", true, "content", List.of(Map.of("type", "text", "text", "Service de consultation indisponible.")));
        }
    }

    private Map<String, Object> stringMap(Map<?, ?> input) {
        Map<String, Object> output = new LinkedHashMap<>();
        input.forEach((key, value) -> output.put(String.valueOf(key), value));
        return output;
    }

    private String toJson(Object value) {
        return String.valueOf(value);
    }
}
