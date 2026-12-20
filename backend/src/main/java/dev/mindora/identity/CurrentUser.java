package dev.mindora.identity;

import java.time.ZoneId;
import java.util.UUID;

/**
 * The user the current request acts for. Modules depend on this interface only, so that
 * authentication (planned with the deployment) can be added without changing them.
 */
public interface CurrentUser {

	UUID id();

	/**
	 * The user's time zone, which decides when their day starts: for reviews due "today", the daily
	 * limit of new cards and the activity of the day.
	 */
	ZoneId zone();

}
