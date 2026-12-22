package com.whatsapp.ai.assistant.service;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import com.whatsapp.ai.assistant.tools.CatalogTools;
import com.whatsapp.ai.wsBot.entity.Message;
import com.whatsapp.ai.wsBot.repository.MessageRepository;

@Service
public class AssistantService {

    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);

    private final CatalogTools catalogTools;
    private final ChatClient chatClient;
    private final MessageRepository messageRepository;

    public AssistantService(ChatClient chatClient, MessageRepository messageRepository, CatalogTools catalogTools) {
        this.chatClient = chatClient;
        this.messageRepository = messageRepository;
        this.catalogTools = catalogTools;
    }

    public String reply(String senderPhone, String userMessage) {
        log.info("AssistantService.reply -> phone={}, userMessage={}", senderPhone, userMessage);

        // Buscamos el historial de mensajes de un numero
        List<Message> messages = messageRepository.findAllBySenderPhoneOrderByCreatedAtAscIdAsc(senderPhone);

        // Solo queremos una lista de los ultimos 6 mensaje, sino serian demasiados que procesar y se podria romper o colgar el programa.
        int fromIndex = Math.max(0, messages.size() - 6);
        List<Message> recentMessages = messages.subList(fromIndex, messages.size());

        // Arma el historial con String Builder para armar el texto de a pedazos
        StringBuilder historial = new StringBuilder();
        for (Message msg : recentMessages) {

            // Es una operacion ternario: if/else, si la direccion es OUTBOUND es asistente y si no lo es termina siendo cliente.
            String rol = "OUTBOUND".equalsIgnoreCase(msg.getDirection()) ? "Asistente" : "Cliente";
            String cuerpo = msg.getBody() == null ? "" : msg.getBody().strip(); // .strip saca espacios en blanco o saltos de linea al principio y final del texto.
            if (cuerpo.length() > 300) {
                cuerpo = cuerpo.substring(0, 300) + "..."; // si el mensaje es muy largo lo corta asi no hay errores con el prompt.
            }
            historial.append(rol).append(": ").append(cuerpo).append("\n");
        }

        // Normaliza el cuerpo en minuscula y revisa si hay alguna palabra clave en ese mensaje relacionadas con las que aparecen abajo.
        String normalized = userMessage == null ? "" : userMessage.toLowerCase(Locale.ROOT);
        boolean consultaCatalogo = normalized.contains("catalogo")
                || normalized.contains("catálogo")
                || normalized.contains("producto")
                || normalized.contains("precio")
                || normalized.contains("stock")
                || normalized.contains("disponible")
                || normalized.contains("sale")
                || normalized.contains("cuesta")
                || normalized.contains("vale");

        log.info("consultaCatalogo={}", consultaCatalogo);

        String catalogoBlock = "";
        if (consultaCatalogo) {
            String catalogo = catalogTools.allProducts();
            log.info("Resultado catalogTools.allProducts():\n{}", catalogo);

            List<String> lineas = catalogo.lines() // separa el texto entero del catalogo en lineas individuales.
                    .map(String::strip)
                    .filter(l -> !l.isBlank())
                    .toList(); // junta el resultado en una lista 

            List<String> filtradas = lineas.stream() // revisa si el mensaje menciona alguna palabras de las que hay abajo. esto es de manera TEMPORAL para preguntar sobre un productos especifico
                                                    // si no contiene el msj algunas de las 3 palabras te devuelve el catalogo si es que se lo preguntas.
                    .filter(l -> {
                        String lower = l.toLowerCase(Locale.ROOT);
                        if (normalized.contains("agua") && lower.contains("agua")) return true;
                        if (normalized.contains("mccombo") && lower.contains("mccombo")) return true;
                        if ((normalized.contains("cable") || normalized.contains("usb")) && lower.contains("cable")) return true;
                        return false;
                    })
                    .toList();

            if (!filtradas.isEmpty()) {
                catalogoBlock = """
                        <PRODUCTO_CONSULTADO>
                        %s
                        </PRODUCTO_CONSULTADO>
                        """.formatted(String.join("\n", filtradas));
            } else {
                catalogoBlock = """
                        <CATALOGO_DB>
                        %s
                        </CATALOGO_DB>
                        """.formatted(catalogo.trim());
            }
        }

        String prompt = """
                Respondé en español natural, amable y directo para WhatsApp.
                No pongas comillas al principio ni al final.
                No empieces la respuesta con "Asis:" ni "Asistente:".
                - Si hay <PRODUCTO_CONSULTADO>, respondé en una sola oración corta con el precio (ej: "El agua mineral 500ml sale $1200.").
                - Si hay <CATALOGO_DB>, empezá con "Estos son los productos disponibles:" y listá cada producto en una línea limpia como "- Nombre: $precio", sin usar barras "|" ni mencionar stock.
                - Nunca inventes productos.

                <HISTORIAL>
                %s
                </HISTORIAL>

                %s

                <MENSAJE_USUARIO>
                %s
                </MENSAJE_USUARIO>
                """.formatted(historial.toString().trim(), catalogoBlock, userMessage);

        String respuesta = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        // recibe la respuesta de la ia y verifica
        if (respuesta != null) {
            respuesta = respuesta.strip();
            if (respuesta.startsWith("\"") && respuesta.endsWith("\"") && respuesta.length() > 1) {
                respuesta = respuesta.substring(1, respuesta.length() - 1).strip();
            }
            if (respuesta.startsWith("Asis:")) {
                respuesta = respuesta.substring("Asis:".length()).strip();
            } else if (respuesta.startsWith("Asistente:")) {
                respuesta = respuesta.substring("Asistente:".length()).strip();
            }
        }

        return respuesta;
    }
}