/*package com.teatro.sicuro.biglietteria;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

/**
 * Questo componente è un "ispettore" che viene eseguito una sola volta,
 * subito dopo l'avvio completo dell'applicazione Spring Boot.
 * Il suo unico scopo è trovare le informazioni su come il bean 'dataSource'
 * è stato creato e stamparle nei log, per avere una prova diretta.

@Component
public class DataSourceInspector implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataSourceInspector.class);

    private final ConfigurableApplicationContext context;

    // Spring inietta automaticamente il "contesto" dell'applicazione,
    // che ci dà accesso a informazioni interne sui bean.
    public DataSourceInspector(ConfigurableApplicationContext context) {
        this.context = context;
    }

    @Override
    public void run(String... args) throws Exception {
        logger.info("--- INIZIO ISPEZIONE DATASOURCE ---");

        try {
            // Prendiamo la "fabbrica" di bean, che conosce la storia di ogni bean.
            ConfigurableListableBeanFactory beanFactory = context.getBeanFactory();

            // Chiediamo la "carta d'identità" (BeanDefinition) del bean chiamato "dataSource".
            // La descrizione della risorsa ci dice da quale file di configurazione proviene.
            String beanDefinitionName = beanFactory.getBeanDefinition("dataSource").getResourceDescription();

            logger.info("======================================================================");
            logger.info("===> IL BEAN 'dataSource' È STATO CREATO DA:");
            logger.info("===> {}", beanDefinitionName);
            logger.info("======================================================================");

        } catch (Exception e) {
            logger.error("Impossibile trovare le informazioni sul creatore della DataSource.", e);
        }

        logger.info("--- FINE ISPEZIONE DATASOURCE ---");
    }
}*/
