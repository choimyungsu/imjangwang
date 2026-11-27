package kr.salzip.imjangwang.dao;

import kr.salzip.imjangwang.util.Db;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * iw_admin_log 접근 객체.
 */
public class AdminLogDao {

    public void write(long adminId, String actionType, String targetType, Long targetId,
                      String description, String ip) {
        String sql = "INSERT INTO iw_admin_log (admin_id, action_type, target_type, target_id, description, ip_address) "
                + "VALUES (?,?,?,?,?,?)";
        Db.update(sql, adminId, actionType, targetType, targetId,
                description == null ? null : (description.length() > 990 ? description.substring(0, 990) : description),
                ip);
    }

    /** 최근 로그 (대시보드). */
    public List<Map<String, Object>> findRecent(int limit) {
        String sql = "SELECT l.log_id, l.action_type, l.target_type, l.target_id, l.description, "
                + "l.ip_address, l.created_at, a.admin_name "
                + "FROM iw_admin_log l LEFT JOIN iw_admin a ON a.admin_id = l.admin_id "
                + "ORDER BY l.log_id DESC LIMIT ?";
        return Db.query(sql, new Db.RowMapper<Map<String, Object>>() {
            @Override
            public Map<String, Object> map(ResultSet rs) throws SQLException {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("logId", rs.getLong("log_id"));
                m.put("actionType", rs.getString("action_type"));
                m.put("targetType", rs.getString("target_type"));
                m.put("targetId", rs.getLong("target_id"));
                m.put("description", rs.getString("description"));
                m.put("ipAddress", rs.getString("ip_address"));
                m.put("adminName", rs.getString("admin_name"));
                java.time.LocalDateTime at = DaoSupport.dt(rs, "created_at");
                m.put("createdAt", at);
                m.put("createdText", at == null ? "" : at.format(
                        java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm")));
                m.put("createdFullText", at == null ? "" : at.format(
                        java.time.format.DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm")));
                return m;
            }
        }, limit);
    }

    public long countToday() {
        return Db.queryLong("SELECT COUNT(*) FROM iw_admin_log WHERE created_at >= CURDATE()");
    }
}
