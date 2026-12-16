package dev.mindora.identity;

import java.util.UUID;

/**
 * The user the current request acts for. Modules depend on this interface only, so that
 * authentication (planned with the deployment) can be added without changing them.
 */
public interface CurrentUser {

	UUID id();

}
