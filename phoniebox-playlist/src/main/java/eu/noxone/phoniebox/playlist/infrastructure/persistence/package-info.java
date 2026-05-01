/**
 * JPA/Hibernate persistence adapters for the playlist feature module.
 *
 * <p>{@link PlaylistIdUserType}, {@link PlaylistItemIdUserType}, and {@link
 * DirectorySourceIdUserType} are registered globally so that Hibernate maps their UUID-backed ID
 * types to {@code VARCHAR} for every field — including {@code @Id} fields where a JPA {@code
 * AttributeConverter} would be silently ignored.
 */
@TypeRegistration(basicClass = PlaylistId.class, userType = PlaylistIdUserType.class)
@TypeRegistration(basicClass = PlaylistItemId.class, userType = PlaylistItemIdUserType.class)
@TypeRegistration(basicClass = DirectorySourceId.class, userType = DirectorySourceIdUserType.class)
package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItemId;
import org.hibernate.annotations.TypeRegistration;
