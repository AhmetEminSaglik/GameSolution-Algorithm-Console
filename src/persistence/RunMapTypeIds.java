package persistence;

import game.RunMapType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** {@link RunMapType} → {@code run_map_type.id} (bkz. docker/initdb/11_run_map_type.sql). */
public final class RunMapTypeIds {

    private RunMapTypeIds() {
    }

    /** DB'deki id'yi dondurur; satir yoksa (yeni/eski DB) ekler. */
    public static int resolve(Connection c, RunMapType type) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO run_map_type (id, code, description) VALUES (?,?,?) ON CONFLICT (id) DO NOTHING")) {
            ps.setInt(1, type.id());
            ps.setString(2, type.name());
            ps.setString(3, type.description());
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT id FROM run_map_type WHERE code = ?")) {
            ps.setString(1, type.name());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("run_map_type'ta " + type.name() + " yok ve eklenemedi");
                }
                return rs.getInt(1);
            }
        }
    }
}
