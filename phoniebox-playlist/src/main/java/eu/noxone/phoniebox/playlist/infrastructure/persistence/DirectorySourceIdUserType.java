package eu.noxone.phoniebox.playlist.infrastructure.persistence;

import eu.noxone.phoniebox.playlist.domain.model.directorysource.DirectorySourceId;
import java.io.Serializable;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.usertype.UserType;

public class DirectorySourceIdUserType implements UserType<DirectorySourceId> {

  @Override
  public int getSqlType() {
    return Types.VARCHAR;
  }

  @Override
  public Class<DirectorySourceId> returnedClass() {
    return DirectorySourceId.class;
  }

  @Override
  public boolean equals(final DirectorySourceId x, final DirectorySourceId y) {
    return Objects.equals(x, y);
  }

  @Override
  public int hashCode(final DirectorySourceId x) {
    return Objects.hashCode(x);
  }

  @Override
  public DirectorySourceId nullSafeGet(
      final ResultSet rs,
      final int position,
      final SharedSessionContractImplementor session,
      final Object owner)
      throws SQLException {
    String value = rs.getString(position);
    return rs.wasNull() ? null : DirectorySourceId.of(value);
  }

  @Override
  public void nullSafeSet(
      final PreparedStatement st,
      final DirectorySourceId value,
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
  public DirectorySourceId deepCopy(final DirectorySourceId value) {
    return value;
  }

  @Override
  public boolean isMutable() {
    return false;
  }

  @Override
  public Serializable disassemble(final DirectorySourceId value) {
    return value == null ? null : value.asString();
  }

  @Override
  public DirectorySourceId assemble(final Serializable cached, final Object owner) {
    return cached == null ? null : DirectorySourceId.of((String) cached);
  }
}
