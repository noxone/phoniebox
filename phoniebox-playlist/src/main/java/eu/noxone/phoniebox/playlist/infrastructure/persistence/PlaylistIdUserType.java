package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.playlist.PlaylistId;
import java.io.Serializable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.UserType;

public class PlaylistIdUserType implements UserType<PlaylistId> {

  @Override
  public int getSqlType() {
    return Types.VARCHAR;
  }

  @Override
  public Class<PlaylistId> returnedClass() {
    return PlaylistId.class;
  }

  @Override
  public boolean equals(final PlaylistId x, final PlaylistId y) {
    return Objects.equals(x, y);
  }

  @Override
  public int hashCode(final PlaylistId x) {
    return Objects.hashCode(x);
  }

  @Override
  public PlaylistId nullSafeGet(
      final ResultSet rs,
      final int position,
      final SharedSessionContractImplementor session,
      final Object owner)
      throws SQLException {
    String value = rs.getString(position);
    return rs.wasNull() ? null : PlaylistId.of(value);
  }

  @Override
  public void nullSafeSet(
      final PreparedStatement st,
      final PlaylistId value,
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
  public PlaylistId deepCopy(final PlaylistId value) {
    return value;
  }

  @Override
  public boolean isMutable() {
    return false;
  }

  @Override
  public Serializable disassemble(final PlaylistId value) {
    return value == null ? null : value.asString();
  }

  @Override
  public PlaylistId assemble(final Serializable cached, final Object owner) {
    return cached == null ? null : PlaylistId.of((String) cached);
  }
}
