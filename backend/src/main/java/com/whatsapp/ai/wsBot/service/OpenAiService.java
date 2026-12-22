package com.whatsapp.ai.wsBot.service;

import com.whatsapp.ai.payment.service.PaymentToolCallingService;
import com.whatsapp.ai.wsBot.config.OpenAiProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OpenAiService {

    // instrucciones base para el modelo de IA, para que genere respuestas claras y breves, evitando bloques largos o formato pesado que cueste leer en el celular
    private static final String SYSTEM_PROMPT = """
            Sos un asistente útil para WhatsApp. Respondé de forma clara, breve y natural,
            evitando bloques largos o formato pesado que cueste leer en el celular.
            
            Cuando eel cliente termine de realizar su pedido y deba pagar para realizar su pedido, utilizá la herramienta
            create_payment_link. Nunca inventes enlaces de pago ni importes.
            Si faltan datos necesarios, solicitáselos al cliente.
            """;

    // RestClient es una clase que facilita la comunicación con servicios web RESTful, permitiendo enviar solicitudes HTTP y recibir respuestas de manera sencilla.
    private final RestClient restClient;
    
    // OpenAiProperties es una clase que encapsula las propiedades de configuración necesarias para interactuar con la API de OpenAI, como la clave de API, el modelo a utilizar y la URL base del servicio.
    private final OpenAiProperties properties;

    /*
     * PAYMENT TOOL CALLING SERVICE
     *
     * Es el servicio que desarrollamos para gestionar las herramientas
     * de pago que puede solicitar el modelo.
     *
     * Tiene dos responsabilidades:
     * 1. Informar al modelo qué herramientas existen.
     * 2. Ejecutar la herramienta cuando el modelo la solicita.
     */
    private final PaymentToolCallingService paymentToolCallingService;
    /*
     * OBJECT MAPPER
     *
     * Permite convertir objetos Java a JSON y JSON a objetos Java.
     *
     * Lo utilizamos para interpretar los argumentos que devuelve Ollama
     * y para enviarle el resultado de la ejecución de las herramientas.
     */
    private final ObjectMapper objectMapper;

    // Cuando se crea el service, le pasa automaticamente el objeto openAiProperties ya cargado con los datos de configuracion de application.yaml, como apiKey, modelo y baseUrl.
    public OpenAiService(OpenAiProperties properties, PaymentToolCallingService paymentToolCallingService, ObjectMapper objectMapper) {
        this.properties = properties;
        this.paymentToolCallingService = paymentToolCallingService;
        this.objectMapper = objectMapper;

        this.restClient = RestClient.builder()
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey()) // le pasa la apiKey en el header de autorizacion para que OpenAI sepa que tiene permiso para usar la API
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE) // el formato que le manda es JSON
                .build();
    }

    // Metodo que va a generar el texto de respuesta a partir del mensaje del usuario, usando la API de OpenAI/Ollama.
    // Arma el payload con el modelo, el prompt del sistema y el mensaje del usuario, hace la llamada a la API y devuelve el texto de respuesta.
    // en JSON
//    public String generateReply(String userMessage) {
//        // Diccionario que representa la estructura de datos que se enviará a la API de OpenAI. Contiene el modelo a utilizar y una lista de mensajes, incluyendo un mensaje del sistema con instrucciones y el mensaje del usuario.
//        Map<String, Object> payload = Map.of(
//                "model", properties.model(),
//                "messages", List.of(
//                        Map.of("role", "system", "content", SYSTEM_PROMPT),
//                        Map.of("role", "user", "content", userMessage)
//                )
//        );
//
//        // Aca sucede la comunicacion con la API de OpenAi/Ollama, se hace la llamada POST con el payload y se espera la respuesta en formato JSON.
//        JsonNode response = restClient.post()
//                .uri("/chat/completions") // endpoint de la API de OpenAI para generar respuestas de chat.
//                .body(payload) // el contenido del mensaje que se envia a la API, en este caso el payload que contiene el modelo y los mensajes.
//                .retrieve() // envia la solicitud y espera la respuesta
//                .body(JsonNode.class); // convierte la respuesta en un objeto JsonNode para poder acceder a los datos de manera estructurada.
//
//        if (response == null) {
//            throw new IllegalStateException("El proveedor de IA devolvió una respuesta vacía");
//        }
//
//        JsonNode contentNode = response.path("choices").path(0).path("message").path("content");
//        if (contentNode.isMissingNode() || contentNode.asText().isBlank()) {
//            throw new IllegalStateException("No se encontró texto en la respuesta de la IA");
//        }
//
//        // Devuelve el contenido de la respuesta de la IA, eliminando espacios en blanco al inicio y al final.
//        return contentNode.asText().trim();
//    }
    /*
     * GENERATE REPLY
     *
     * Recibe el mensaje del cliente y devuelve la respuesta final del modelo.
     *
     * El método también se encarga de ejecutar las herramientas cuando
     * Ollama solicita realizar alguna operación.
     */
    public String generateReply(String userMessage) {

        /*
         * HISTORIAL DE MENSAJES
         *
         * La API de chat trabaja con una lista de mensajes.
         *
         * Cada mensaje tiene un rol:
         * - system: instrucciones generales.
         * - user: mensaje del cliente.
         * - assistant: respuesta del modelo.
         * - tool: resultado de una herramienta ejecutada.
         *
         * Utilizamos ArrayList porque necesitamos agregar mensajes
         * durante el procesamiento de la conversación.
         */
        List<Object> messages = new ArrayList<>();

        // Agregamos las instrucciones generales del asistente.
        messages.add(Map.of("role", "system","content", SYSTEM_PROMPT));

        // Agregamos el mensaje que escribió el cliente.
        messages.add(Map.of("role", "user", "content", userMessage));

        /*
         * CICLO DE TOOL CALLING
         *
         * El modelo puede solicitar ejecutar una herramienta.
         * Después de ejecutarla, debemos enviarle el resultado para
         * que pueda continuar y generar una respuesta.
         *
         * Permitimos hasta 3 rondas de ejecución de herramientas.
         * La cuarta iteración queda reservada para obtener la respuesta final.
         *
         * Esto evita que el modelo entre en un ciclo infinito de herramientas.
         */
        for (int iteration = 0; iteration < 4; iteration++) {

            /*
             * PAYLOAD
             *
             * Es el cuerpo JSON que enviamos a Ollama.
             *
             * Contiene:
             * - model: modelo que queremos utilizar.
             * - messages: historial de mensajes.
             * - tools: herramientas disponibles para el modelo.
             *
             * getToolDefinitions() obtiene la definición de create_payment_link desde PaymentToolCallingService.
             */
            Map<String, Object> payload = Map.of(
                    "model", properties.model(),
                    "messages", messages,
                    "tools", paymentToolCallingService.getToolDefinitions()
            );

            /*
             * SOLICITUD HTTP
             *
             * Enviamos el payload al endpoint de chat completions.
             *
             * Ollama procesa los mensajes y puede devolver:
             * 1. Una respuesta normal en texto.
             * 2. Una solicitud para ejecutar una herramienta.
             */
            JsonNode response = restClient.post()
                    .uri("/chat/completions")
                    .body(payload)
                    .retrieve()
                    .body(JsonNode.class);

            // Comprobamos que el proveedor haya devuelto una respuesta.
            if (response == null) {
                throw new IllegalStateException(
                        "El proveedor de IA devolvió una respuesta vacía"
                );
            }

            /*
             * EXTRAEMOS EL MENSAJE DEL ASISTENTE
             *
             * La respuesta de la API tiene una estructura similar a:
             *
             * choices
             *   └── 0
             *       └── message
             *           ├── role
             *           ├── content
             *           └── tool_calls
             *
             * Accedemos directamente al mensaje generado por el modelo.
             */
            JsonNode assistantMessage = response
                    .path("choices")
                    .path(0)
                    .path("message");

            if (assistantMessage.isMissingNode()) {
                throw new IllegalStateException(
                        "No se encontró el mensaje del asistente"
                );
            }

            /*
             * DETECTAMOS TOOL CALLS
             *
             * tool_calls contiene las herramientas que el modelo
             * quiere que ejecutemos.
             *
             * Si no existe o está vacío, significa que el modelo
             * no está solicitando ninguna herramienta.
             */
            JsonNode toolCalls = assistantMessage.path("tool_calls");

            /*
             * CASO 1: RESPUESTA NORMAL
             *
             * Si no hay herramientas para ejecutar, extraemos
             * el texto que generó el modelo y lo devolvemos.
             *
             * Este es el comportamiento habitual cuando el cliente
             * simplemente hace una consulta.
             */
            if (!toolCalls.isArray() || toolCalls.isEmpty()) {

                JsonNode contentNode = assistantMessage.path("content");

                // Validamos que exista contenido para devolver.
                if (contentNode.isMissingNode()
                        || contentNode.isNull()
                        || contentNode.asText().isBlank()) {
                    throw new IllegalStateException(
                            "No se encontró texto en la respuesta de la IA"
                    );
                }
                // Devolvemos el texto sin espacios innecesarios.
                return contentNode.asText().trim();
            }

            /*
             * CASO 2: EL MODELO SOLICITA UNA HERRAMIENTA
             *
             * Primero agregamos el mensaje original del asistente al historial.
             *
             * Esto es importante porque contiene tool_calls.
             * Ollama necesita conocer qué herramientas había solicitado
             * para poder relacionarlas con los resultados posteriores.
             */
            messages.add(assistantMessage);

            /*
             * LÍMITE DE EJECUCIONES
             *
             * Si llegamos a la cuarta iteración y el modelo vuelve
             * a solicitar herramientas, detenemos el proceso.
             *
             * Así reservamos esa última iteración para una respuesta final.
             */
            if (iteration == 3) {
                throw new IllegalStateException(
                        "Se alcanzó el límite de ejecuciones de herramientas"
                );
            }

            /*
             * EJECUTAMOS LAS HERRAMIENTAS SOLICITADAS
             *
             * Puede haber una o varias solicitudes dentro de tool_calls.
             *
             * Por cada una:
             * 1. Obtenemos su identificador.
             * 2. Obtenemos el nombre de la herramienta.
             * 3. Obtenemos sus argumentos.
             * 4. Ejecutamos la herramienta correspondiente.
             * 5. Agregamos el resultado al historial.
             */
            for (JsonNode toolCall : toolCalls) {

                /*
                 * ID DE LA SOLICITUD
                 *
                 * Cada tool_call tiene un identificador único.
                 *
                 * Debemos devolver ese mismo identificador
                 * cuando enviemos el resultado de la herramienta.
                 */
                String toolCallId = toolCall.path("id").asText();

                // Obtenemos los datos de la función solicitada.
                JsonNode function = toolCall.path("function");

                /*
                 * NOMBRE DE LA HERRAMIENTA
                 *
                 * En nuestro caso esperamos:
                 *
                 * create_payment_link
                 *
                 * Ese nombre permite identificar qué operación
                 * debe ejecutar PaymentToolCallingService.
                 */
                String toolName = function.path("name").asText();

                /*
                 * ARGUMENTOS
                 *
                 * Son los parámetros que el modelo considera necesarios.
                 *
                 * Por ejemplo:
                 *
                 * {
                 *   "orderId": 1,
                 *   "payerEmail": "cliente@email.com"
                 * }
                 */
                JsonNode argumentsNode = function.path("arguments");

                if (toolCallId.isBlank()) {
                    throw new IllegalStateException(
                            "La llamada a la herramienta no tiene identificador"
                    );
                }

                try {
                    /*
                     * CONVERTIMOS LOS ARGUMENTOS
                     *
                     * Dependiendo del proveedor o modelo, arguments
                     * puede llegar como:
                     *
                     * - Un texto que contiene JSON.
                     * - Un objeto JSON directamente.
                     *
                     * Si es texto, lo convertimos a JsonNode.
                     * Si ya es un objeto, lo utilizamos directamente.
                     */
                    JsonNode arguments = argumentsNode.isString()
                            ? objectMapper.readTree(argumentsNode.asText())
                            : argumentsNode;
                    /*
                     * EJECUCIÓN DE LA HERRAMIENTA
                     *
                     * Delegamos el trabajo a PaymentToolCallingService.
                     *
                     * Este servicio:
                     * - Comprueba el nombre de la herramienta.
                     * - Valida los argumentos.
                     * - Llama a PaymentTools.
                     * - PaymentTools utiliza MercadoPagoService.
                     *
                     * El resultado contiene si la operación fue exitosa,
                     * un mensaje y los datos del enlace de pago.
                     */
                    var result = paymentToolCallingService.execute(
                            toolName,
                            arguments
                    );

                    /*
                     * DEVOLVEMOS EL RESULTADO AL MODELO
                     *
                     * Agregamos un mensaje con role = tool.
                     *
                     * tool_call_id debe coincidir con el ID de la
                     * solicitud original.
                     *
                     * El contenido se convierte a JSON para que
                     * el modelo pueda interpretar el resultado.
                     */
                    messages.add(Map.of(
                            "role", "tool",
                            "tool_call_id", toolCallId,
                            "content", objectMapper.writeValueAsString(result)
                    ));

                } catch (RuntimeException e) {
                    /*
                     * MANEJO DE ERRORES
                     *
                     * Si los argumentos son inválidos o la herramienta
                     * devuelve un error, no interrumpimos inmediatamente
                     * el intercambio con el modelo.
                     *
                     * Le enviamos el error como resultado de la herramienta
                     * para que pueda informar al cliente que no pudo
                     * completar la operación.
                     */
                    messages.add(Map.of(
                            "role", "tool",
                            "tool_call_id", toolCallId,
                            "content", objectMapper.writeValueAsString(
                                    Map.of(
                                            "success", false,
                                            "message", e.getMessage() == null
                                                    ? "No se pudo ejecutar la herramienta"
                                                    : e.getMessage()
                                    )
                            )
                    ));
                }
            }
            /*
             * FIN DE LA ITERACIÓN
             *
             * Ya ejecutamos las herramientas solicitadas.
             *
             * Volvemos al inicio del ciclo:
             * enviamos nuevamente todos los mensajes a Ollama,
             * incluyendo los resultados de las herramientas.
             *
             * El modelo podrá interpretar esos resultados y generar
             * una respuesta final para el cliente.
             */
        }

        throw new IllegalStateException(
                "Se alcanzó el límite de ejecuciones de herramientas"
        );
    }
}