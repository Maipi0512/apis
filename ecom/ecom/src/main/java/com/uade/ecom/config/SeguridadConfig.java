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
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(req -> req
                        .requestMatchers("/auth/**").permitAll()
                        .requestMatchers("/error/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/productos/admin").hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/categorias/**", "/productos/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/categorias/**", "/productos/**")
                        .hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/categorias/**", "/productos/**")
                        .hasAuthority("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/categorias/**", "/productos/**")
                        .hasAuthority("ADMIN")
                        // va antes que la regla de abajo: cancelar su propio pedido
                        // lo puede hacer el CLIENTE (el service valida que sea suyo)
                        .requestMatchers(HttpMethod.PUT, "/pedidos/*/cancelar").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/pedidos/**").hasAuthority("ADMIN")
                        // comprar es un acto de CLIENTE: si el ADMIN pudiera pagar,
                        // se crearia un pedido/pago "de prueba" que descuenta stock
                        // real y mete plata en caja sin que haya un cliente de verdad
                        .requestMatchers(HttpMethod.POST, "/pagos").hasAuthority("CLIENTE")
                        .anyRequest().authenticated())
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
                .authenticationProvider(authenticationProvider)
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(jwtAuthEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler))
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
