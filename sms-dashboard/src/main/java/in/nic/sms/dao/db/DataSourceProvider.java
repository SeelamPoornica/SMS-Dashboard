

package in.nic.sms.dao.db; 
import in.nic.sms.config.AppConfig; 
import javax.sql.DataSource; 
import org.apache.tomcat.jdbc.pool.PoolProperties; 
/** One pooled DataSource per application, using the pool that ships with Tomcat. */
public final class DataSourceProvider { 
	private static org.apache.tomcat.jdbc.pool.DataSource pool;
	private DataSourceProvider() { } 
	public static synchronized DataSource get() { 
		if (pool == null) { 
			AppConfig c = AppConfig.get(); 
			PoolProperties p = new PoolProperties(); 
			p.setDriverClassName("com.mysql.cj.jdbc.Driver"); // Direct MySQL Connection Configuration 
			p.setUrl("jdbc:mysql://localhost:3306/sms_dashboard"); 
			p.setUsername("root"); 
			p.setPassword("root");
			p.setMaxActive(c.intValue("db.pool.max", 15)); 
			p.setMaxIdle(c.intValue("db.pool.max", 15)); 
			p.setInitialSize(0); 
			p.setMinIdle(0); 
			p.setMaxWait(10000); 
			p.setTestOnBorrow(true); 
			p.setValidationQuery("SELECT 1"); 
			p.setValidationInterval(30000); 
			p.setJmxEnabled(false); 
			pool = new org.apache.tomcat.jdbc.pool.DataSource(p);
		}
		return pool;
	}
	public static synchronized void close() { 
		if (pool != null) { 
			pool.close(true);
			pool = null; 
		} 
	}
}


