package dev.mindora;

import java.io.IOException;
import java.time.Duration;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

/**
 * Serves the compiled web app (copied into {@code static/} by the Dockerfile). Any path that is not a
 * file and not under {@code /api} gets {@code index.html}, so that the app's own routes (e.g.
 * {@code /domains/bahasa-indonesia}) can be opened directly or reloaded.
 */
@Configuration(proxyBeanMethods = false)
class WebAppConfiguration implements WebMvcConfigurer {

	private static final String STATIC = "classpath:/static/";

	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		// Vite puts a hash in these file names: they never change, so browsers may keep them.
		registry.addResourceHandler("/assets/**")
			.addResourceLocations(STATIC + "assets/")
			.setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());

		// index.html must always be checked, so that a new deployment shows at once.
		registry.addResourceHandler("/**")
			.addResourceLocations(STATIC)
			.setCacheControl(CacheControl.noCache())
			.resourceChain(true)
			.addResolver(new IndexFallback());
	}

	private static final class IndexFallback extends PathResourceResolver {

		@Override
		protected Resource getResource(String resourcePath, Resource location) throws IOException {
			Resource file = location.createRelative(resourcePath);
			if (file.isReadable()) {
				return file;
			}
			if (resourcePath.startsWith("api/")) {
				return null;
			}
			Resource index = new ClassPathResource("static/index.html");
			return index.isReadable() ? index : null;
		}

	}

}
