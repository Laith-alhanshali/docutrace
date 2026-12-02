package com.laith.docutrace.agents;

// JADE configuration and runtime classes
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;

// Spring dependency injection and configuration
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JadeConfig {

    // Spring creates this bean during application startup.
    // When Spring shuts down, it calls kill() on the container.
    @Bean(destroyMethod = "kill")

    public AgentContainer mainContainer(
            // Read GUI setting from application.properties
            @Value("${docutrace.agents.gui}") boolean gui,

            // Read JADE port from application.properties
            @Value("${docutrace.agents.port}") int port
    ) {

        // Obtain the JADE runtime
        Runtime runtime = Runtime.instance();

        // JADE should not terminate the entire JVM
        // when its platform shuts down.
        runtime.setCloseVM(false);

        // Create a JADE configuration profile
        Profile profile = new ProfileImpl();

        // Configure the local host
        profile.setParameter(Profile.LOCAL_HOST, "localhost");

        // Disable the external MTP service
        profile.setParameter(Profile.NO_MTP, "true");

        // Specify where the main container is located
        profile.setParameter(Profile.MAIN_HOST, "localhost");

        // Configure the main container's port
        // Convert int to String because JADE profile parameters are strings.
        profile.setParameter(Profile.MAIN_PORT, String.valueOf(port));

        // Enable or disable the JADE GUI
        // Convert boolean to String.
        profile.setParameter(Profile.GUI, String.valueOf(gui));

        // Create the JADE main container using this profile
        // Return it so Spring can manage it as a bean.
        return runtime.createMainContainer(profile);
    }
}