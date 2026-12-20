package com.whatsapp.ai.assistant.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import com.whatsapp.ai.catalog.repository.CategoryRepository;
import com.whatsapp.ai.catalog.repository.ProductRepository;
import com.whatsapp.ai.catalog.service.CategoryService;
import com.whatsapp.ai.catalog.service.ProductService;


// clase que se comunica con la base de datos para leer los productos de postgreSQL y devolverlos como texto.
// ToolsCalling es una herramienta que se le otorga a la IA, nosotros programamos una funcion y en ves de que la ia genere algo al azar hace uso de la funcion especifica y contesta en base a lo que devolvio
// Flujo: IA --> Llama a la funcion --> Obtiene los datos reales de la BD --> Se los da a la IA --> La IA arma el mensaje con los datos y contesta.
@Component
public class CatalogTools {
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductService productService;
    private final CategoryService categoryService;


    public CatalogTools(ProductRepository productRepository, CategoryRepository categoryRepository,
            ProductService productService, CategoryService categoryService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @Tool(description = "Devuelve los productos disponibles del catálogo con su nombre y precio.")
    public String allProducts() {
        var products = productRepository.findAll();
        if (products.isEmpty()) {
            return "No hay productos cargados en el catálogo.";
        }

        // String builder es para armar textos de a pedazos mas si se usa el for asi por cada pasada no se reinicia el texto y solo lo arma para al final tener el texto entero armado
        StringBuilder sb = new StringBuilder();
        for (var p : products) {
            // Filtrás los que no están disponibles o no tienen stock
            if (!Boolean.TRUE.equals(p.getAvailable()) || (p.getStock() != null && p.getStock() <= 0)) {
                continue;
            }
            sb.append("- ")
              .append(p.getName())
              .append(" | Precio: $").append(p.getPrice())
              .append("\n");
        }

        if (sb.isEmpty()) {
            return "Por el momento no hay productos con stock disponible.";
        }
        return sb.toString();
    }
    
}
