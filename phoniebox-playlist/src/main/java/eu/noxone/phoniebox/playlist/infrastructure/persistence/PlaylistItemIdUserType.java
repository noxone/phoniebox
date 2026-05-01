package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistItemId;
import java.io.Serializable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.UserType;

public class PlaylistItemIdUserType implements UserType<PlaylistItemId> {

  @Override
  public int getSqlType() {
    return Types.VARCHAR;
  }

  @Override
  public Class<PlaylistItemId> returnedClass() {
    return PlaylistItemId.class;
  }

  @Override
  public boolean equals(final PlaylistItemId x, final PlaylistItemId y) {
    return Objects.equals(x, y);
  }

  @Override
  public int hashCode(final PlaylistItemId x) {
    return Objects.hashCode(x);
  }

  @Override
  public PlaylistItemId nullSafeGet(
      final ResultSet rs,
      final int position,
      final SharedSessionContractImplementor session,
      final Object owner)
      throws SQLException {
    String value = rs.getString(position);
    return rs.wasNull() ? null : PlaylistItemId.of(value);
  }

  @Override
  public void nullSafeSet(
      final PreparedStatement st,
      final PlaylistItemId value,
      final int index,
      final SharedSessionContractImplementor session)
      throws SQLException {
    if (value == null) {
      st.setNull(index, Types.VARCHAR);
    } else {
      st.setString(index, value.asString());
    }
  }

  @Override
  public PlaylistItemId deepCopy(final PlaylistItemId value) {
    return value;
  }

  @Override
  public boolean isMutable() {
    return false;
  }

  @Override
  public Serializable disassemble(final PlaylistItemId value) {
    return value == null ? null : value.asString();
  }

  @Override
  public PlaylistItemId assemble(final Serializable cached, final Object owner) {
    return cached == null ? null : PlaylistItemId.of((String) cached);
  }
}
