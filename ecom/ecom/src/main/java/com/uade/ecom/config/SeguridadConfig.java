package com.uade.ecom.config;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Cadena de filtros de Spring Security: que endpoints son publicos y
 * cuales requieren JWT, mas el orden en que se aplica el filtro propio
 * (JwtAutenticacionFilter) respecto del filtro de Spring.
 *
 * "/auth/**" queda publico (ahi es donde se registra/loguea un usuario
 * para conseguir el token). El catalogo que ve un visitante (categorias,
 * productos) se puede LEER sin login, como en cualquier tienda online
 * (Mercado Libre, etc.), pero crearlo/editarlo/borrarlo es solo de
 * ADMIN. Cambiar el estado de un Pedido (PUT) tambien es solo de ADMIN.
 * El resto (carritos, items de carrito, pedidos, pagos, detalles de
 * pedido) queda para cualquier usuario autenticado -- el filtro de "es
 * mio o soy admin" para Carrito y Pedido se hace en el service (ver
 * CarritoServiceImpl/PedidoServiceImpl), porque Spring Security por si
 * solo no sabe de quien es cada fila.
 *
 * CORS: el frontend (Vite, http://localhost:5173) corre en otro puerto que
 * el backend, y el navegador bloquea esos pedidos salvo que el backend
 * diga que ese origen esta permitido. Sin esto, ningun fetch del front
 * llega (ni siquiera el login).
 */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    @Autowired
    private JwtAutenticacionFilter jwtAuthFilter;

    @Autowired
    private AuthenticationProvider authenticationProvider;

    @Autowired
    private JwtAuthEntryPoint jwtAuthEntryPoint;

    @Autowired
    private JwtAccessDeniedHandler jwtAccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // Sin CSRF: no usamos cookies de sesion, el usuario se identifica
                // con el token JWT que viaja en el header Authorization
                .csrf(AbstractHttpConfigurer::disable)
                // CORS: usa la configuracion de corsConfigurationSource() (abajo)
                .cors(Customizer.withDefaults())

                // ===================== PERMISOS POR ENDPOINT =====================
                // Una regla por endpoint, agrupadas por quien puede usarlas.
                // Spring revisa las reglas de arriba hacia abajo y aplica la
                // PRIMERA que coincide.
                .authorizeHttpRequests(req -> req

                        // ---------- 0. EXCEPCION (tiene que ir primera) ----------
                        // "GET /productos/{id}" (publico, mas abajo) tambien coincide
                        // con "/productos/admin" ("admin" como si fuera un id). Si esta
                        // regla fuera despues, la lista del admin quedaria publica.
                        .requestMatchers(HttpMethod.GET, "/productos/admin").hasAuthority("ADMIN")      // productos activos e inactivos

                        // ---------- 1. PUBLICOS: sin login ----------
                        .requestMatchers(HttpMethod.POST, "/auth/registro").permitAll()                 // crear cuenta
                        .requestMatchers(HttpMethod.POST, "/auth/login").permitAll()                    // ingresar (devuelve el token)
                        .requestMatchers("/error").permitAll()                                          // respuesta de error de Spring
                        .requestMatchers(HttpMethod.GET, "/categorias").permitAll()                     // listar categorias
                        .requestMatchers(HttpMethod.GET, "/categorias/{id}").permitAll()                // ver una categoria
                        .requestMatchers(HttpMethod.GET, "/productos").permitAll()                      // catalogo (solo activos)
                        .requestMatchers(HttpMethod.GET, "/productos/{id}").permitAll()                 // ver un producto
                        .requestMatchers(HttpMethod.GET, "/productos/{id}/imagen").permitAll()          // foto del producto

                        // ---------- 2. SOLO ADMIN ----------
                        // Categorias
                        .requestMatchers(HttpMethod.POST, "/categorias").hasAuthority("ADMIN")                          // crear categoria
                        .requestMatchers(HttpMethod.PUT, "/categorias/{id}").hasAuthority("ADMIN")                      // renombrar categoria
                        .requestMatchers(HttpMethod.DELETE, "/categorias/{id}").hasAuthority("ADMIN")                   // borrar categoria
                        // Productos
                        .requestMatchers(HttpMethod.POST, "/productos").hasAuthority("ADMIN")                           // crear producto
                        .requestMatchers(HttpMethod.PUT, "/productos/{id}").hasAuthority("ADMIN")                       // modificar producto
                        .requestMatchers(HttpMethod.DELETE, "/productos/{id}").hasAuthority("ADMIN")                    // dar de baja (baja logica)
                        .requestMatchers(HttpMethod.PUT, "/productos/{id}/activar").hasAuthority("ADMIN")               // reactivar producto
                        .requestMatchers(HttpMethod.POST, "/productos/{id}/imagen").hasAuthority("ADMIN")               // subir foto
                        // Variantes (color / numero) de un producto
                        .requestMatchers(HttpMethod.POST, "/productos/{id}/variantes").hasAuthority("ADMIN")            // agregar variante
                        .requestMatchers(HttpMethod.PUT, "/productos/{id}/variantes/{varianteId}").hasAuthority("ADMIN")    // modificar variante
                        .requestMatchers(HttpMethod.DELETE, "/productos/{id}/variantes/{varianteId}").hasAuthority("ADMIN") // borrar variante
                        // Pedidos
                        .requestMatchers(HttpMethod.PUT, "/pedidos/{id}").hasAuthority("ADMIN")                         // cambiar estado del pedido

                        // ---------- 3. SOLO CLIENTE ----------
                        // Comprar es un acto de CLIENTE: si el ADMIN pudiera pagar, se
                        // crearia un pedido "de prueba" que descuenta stock real
                        .requestMatchers(HttpMethod.POST, "/pagos").hasAuthority("CLIENTE")             // pagar el carrito (crea el pedido)

                        // ---------- 4. CUALQUIER USUARIO LOGUEADO ----------
                        // Que cada uno vea o toque solo lo SUYO (su carrito, sus pedidos,
                        // sus pagos) lo controla el service (validarDueño), porque
                        // Spring Security no sabe de quien es cada fila de la base.
                        // Carrito
                        .requestMatchers(HttpMethod.GET, "/carritos").authenticated()                   // ver mi carrito
                        .requestMatchers(HttpMethod.DELETE, "/carritos").authenticated()                // vaciar mi carrito
                        .requestMatchers(HttpMethod.POST, "/carritos/items").authenticated()            // agregar al carrito
                        .requestMatchers(HttpMethod.PUT, "/carritos/items/{productoId}").authenticated()    // cambiar cantidad
                        .requestMatchers(HttpMethod.DELETE, "/carritos/items/{productoId}").authenticated() // sacar del carrito
                        // Pagos
                        .requestMatchers(HttpMethod.GET, "/pagos").authenticated()                      // mis pagos (admin: todos)
                        .requestMatchers(HttpMethod.GET, "/pagos/metodos").authenticated()              // metodos de pago disponibles
                        .requestMatchers(HttpMethod.GET, "/pagos/{id}").authenticated()                 // ver un pago
                        // Pedidos
                        .requestMatchers(HttpMethod.GET, "/pedidos").authenticated()                    // mis pedidos (admin: todos)
                        .requestMatchers(HttpMethod.GET, "/pedidos/{id}").authenticated()               // ver un pedido
                        .requestMatchers(HttpMethod.PUT, "/pedidos/{id}/cancelar").authenticated()      // cancelar mi pedido
                        // Mi cuenta
                        .requestMatchers(HttpMethod.GET, "/usuarios/me").authenticated()                // ver mis datos
                        .requestMatchers(HttpMethod.PUT, "/usuarios/me").authenticated()                // editar mis datos

                        // ---------- CUALQUIER OTRA RUTA ----------
                        // Red de seguridad: lo que no esta en la lista pide login
                        .anyRequest().authenticated())

                // ========================= JWT =========================
                // STATELESS: el servidor no guarda sesiones; en cada pedido el
                // usuario se identifica con su token
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
                // Como se valida email + contraseña al hacer login (BCrypt)
                .authenticationProvider(authenticationProvider)
                // Respuestas de error de seguridad con mensaje:
                // 401 = no mando token o es invalido | 403 = logueado pero sin permiso
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler))
                // Nuestro filtro lee el token del header "Authorization: Bearer ..."
                // ANTES que el filtro de login de Spring, y deja cargado quien es
                // el usuario para que se apliquen las reglas de arriba
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
