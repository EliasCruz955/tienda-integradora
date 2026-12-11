package bot;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.IOException;

public class LogicaBot {

    private final ClienteApi api = new ClienteApi();

    public String responder(String mensaje) {

        String texto = mensaje.trim();

        if (texto.startsWith("/")) {
            texto = texto.substring(1);
        }

        String[] partes = texto.split("\\s+", 2);

        try {
            switch (partes[0].toLowerCase()) {

                case "listar":
                    return listar();

                case "buscar":
                    if (partes.length < 2) {
                        return "Escribe: buscar 1";
                    }
                    return buscar(partes[1]);

                case "categorias":
                    return categorias();

                case "agregar":
                    if (partes.length < 2) {
                        return "Escribe: agregar nombre|precio|stock|categoriaId";
                    }
                    return agregar(partes[1]);

                default:
                    return """
                            Bienvenido a la tienda.

                            Comandos disponibles:
                            listar
                            buscar 1
                            categorias
                            agregar
                            """;
            }

        } catch (NumberFormatException e) {
            return "Introduce valores numericos validos.";

        } catch (IOException e) {
            return "No se pudo comunicar con la API o leer las credenciales.";

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Peticion interrumpida.";

        } catch (Exception e) {
            e.printStackTrace();
            return "Error al procesar la respuesta.";
        }
    }

    private String listar()
            throws IOException, InterruptedException {

        String json = api.get("/products");

        if (json == null) {
            return "Catalogo no disponible.";
        }

        JSONArray productos = new JSONArray(json);

        return mostrarLista(productos);
    }

    private String buscar(String id)
            throws IOException, InterruptedException {

        long numero = Long.parseLong(id.trim());

        if (numero <= 0) {
            return "El ID debe ser positivo.";
        }

        String json = api.get("/products/" + numero);

        if (json == null) {
            return "No existe el producto con ID " + numero;
        }

        return mostrarProducto(new JSONObject(json));
    }

    private String categorias()
            throws IOException, InterruptedException {

        String json = api.get("/categories");

        if (json == null) {
            return "Categorias no disponibles.";
        }

        JSONArray categorias = new JSONArray(json);

        if (categorias.isEmpty()) {
            return "No hay categorias registradas.";
        }

        StringBuilder respuesta = new StringBuilder();

        for (int i = 0; i < categorias.length(); i++) {

            JSONObject categoria = categorias.getJSONObject(i);

            long id = categoria.getLong("id");

            respuesta.append("CATEGORIA: ")
                    .append(categoria.getString("name"))
                    .append(" (ID: ").append(id).append(")\n\n");

            String datos = api.get(
                    "/categories/" + id + "/products"
            );

            if (datos != null) {
                respuesta.append(
                        mostrarLista(new JSONArray(datos))
                );
            } else {
                respuesta.append("Categoria no disponible.");
            }

            respuesta.append("\n\n");
        }

        return respuesta.toString();
    }

    private String agregar(String datos)
            throws IOException, InterruptedException {

        String[] valores = datos.split("\\|", -1);

        if (valores.length != 4) {
            return "Formato: agregar nombre|precio|stock|categoriaId";
        }

        String nombre = valores[0].trim();
        double precio = Double.parseDouble(valores[1].trim());
        int stock = Integer.parseInt(valores[2].trim());
        long categoriaId = Long.parseLong(valores[3].trim());

        if (nombre.isBlank() || !Double.isFinite(precio)
                || precio <= 0 || stock < 0 || categoriaId <= 0) {
            return "Verifica los datos del producto.";
        }

        JSONObject producto = new JSONObject();

        producto.put("name", nombre);
        producto.put("price", precio);
        producto.put("stock", stock);
        producto.put("categoryId", categoriaId);

        int codigo = api.post("/products", producto.toString());

        switch (codigo) {

            case 201:
                return "Producto registrado correctamente: " + nombre;

            case 400:
                return "Datos incorrectos.";

            case 401:
                return "Credenciales incorrectas.";

            case 404:
                return "La categoria no existe.";

            default:
                return "Error HTTP: " + codigo;
        }
    }

    private String mostrarLista(JSONArray productos) {

        if (productos.isEmpty()) {
            return "No hay productos registrados.";
        }

        StringBuilder respuesta = new StringBuilder();

        for (int i = 0; i < productos.length(); i++) {
            respuesta.append(
                    mostrarProducto(productos.getJSONObject(i))
            );
            respuesta.append("\n\n");
        }

        return respuesta.toString();
    }

    private String mostrarProducto(JSONObject p) {

        String respuesta =
                "ID: " + p.getLong("id") + "\n" +
                        "Producto: " + p.getString("name") + "\n" +
                        "Precio: $" + p.getDouble("price") + "\n" +
                        "Stock: " + p.getInt("stock") + "\n" +
                        "Categoria: " + p.getString("categoryName");

        if (p.has("precioFinal") && !p.isNull("precioFinal")) {

            respuesta += "\nDescuento: " +
                    p.optInt("porcentajeDescuento") + "%" +
                    "\nPrecio final: $" +
                    p.getDouble("precioFinal");

        } else {
            respuesta += "\nDescuento no disponible.";
        }

        return respuesta;
    }
}