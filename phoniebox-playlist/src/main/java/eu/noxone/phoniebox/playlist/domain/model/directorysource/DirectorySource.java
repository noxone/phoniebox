package eu.noxone.phoniebox.playlist.domain.model.directorysource;

import eu.noxone.phoniebox.shared.domain.DefaultDomainEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "directory_sources")
public class DirectorySource extends DefaultDomainEntity<DirectorySourceId> {

  @Id
  @Column(name = "id", nullable = false, updatable = false)
  private DirectorySourceId id;

  @Column(name = "name", nullable = false)
  private SourceName name;

  @Column(name = "path", nullable = false)
  private SourcePath path;

  @Column(name = "scan_mode", nullable = false)
  private ScanMode scanMode;

  protected DirectorySource() {}

  private DirectorySource(
      final DirectorySourceId id,
      final SourceName name,
      final SourcePath path,
      final ScanMode scanMode) {
    this.id = Objects.requireNonNull(id);
    this.name = Objects.requireNonNull(name);
    this.path = Objects.requireNonNull(path);
    this.scanMode = Objects.requireNonNull(scanMode);
  }

  public static DirectorySource create(
      final SourceName name, final SourcePath path, final ScanMode scanMode) {
    return new DirectorySource(DirectorySourceId.newId(), name, path, scanMode);
  }

  public void update(final SourceName name, final SourcePath path, final ScanMode scanMode) {
    this.name = Objects.requireNonNull(name);
    this.path = Objects.requireNonNull(path);
    this.scanMode = Objects.requireNonNull(scanMode);
  }

  @Override
  public DirectorySourceId getId() {
    return id;
  }

  public SourceName getName() {
    return name;
  }

  public SourcePath getPath() {
    return path;
  }

  public ScanMode getScanMode() {
    return scanMode;
  }
}
