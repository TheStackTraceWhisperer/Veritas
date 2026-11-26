model('Customer Churn ML Lineage') {
    description 'Non-C4 data engineering and machine-learning feature pipeline model'

    vocabulary('ml-lineage') {
        elementKind('source') {
            tags 'upstream'
        }
        elementKind('pipeline') {
            allows 'stage'
        }
        elementKind('stage')
        elementKind('dataset') {
            tags 'data'
        }
        elementKind('artifact') {
            tags 'model-artifact'
        }
        elementKind('dashboard') {
            tags 'bi'
        }

        relationKind('ingests')
        relationKind('transforms')
        relationKind('trains')
        relationKind('serves')
        relationKind('monitors')
    }

    def addIngestSource = { String id, String label, boolean hasPii ->
        source(id, label) {
            props pii: hasPii, format: 'Parquet/CDC'
            if (hasPii) {
                tags 'pii'
            }
        }
    }

    def crmDb = addIngestSource('crm-db', 'CRM Customer Table', true)
    def clickstream = addIngestSource('clickstream', 'Web Clickstream Events', false)

    def rawLake = dataset('raw-lake', 'Bronze Raw Zone') {
        props retentionDays: 90, pii: true
        tags 'pii'
    }
    def featureStore = dataset('feature-store', 'Churn Feature Table') {
        props retentionDays: 365, pii: false
    }

    pipeline('etl-pipeline', 'Daily Feature ETL') {
        props slaMinutes: 30

        def extract = stage('extract', 'CDC Extract') {
            description 'Normalizes schemas and masks PII'
        }
        def aggregate = stage('aggregate', 'Session Aggregator') {
            description 'Computes 7d and 30d engagement windows'
        }

        crmDb.ingests(extract, 'Debezium CDC')
        clickstream.ingests(extract, 'Kafka Stream')
        extract.transforms(rawLake, 'Writes raw partitions')
        rawLake.transforms(aggregate, 'Reads bronze')
        aggregate.transforms(featureStore, 'Upserts features')
    }

    pipeline('training-pipeline', 'Model Training Pipeline') {
        props slaMinutes: 120

        def trainStage = stage('train-stage', 'XGBoost Trainer') {
            description 'Cross-validated weekly training run'
        }
        def evalStage = stage('eval-stage', 'Fairness & Drift Eval') {
            description 'Checks AUC >= 0.85 and feature drift'
        }

        featureStore.trains(trainStage, 'Training snapshot')
        trainStage.transforms(evalStage, 'Candidate model')
    }

    def churnModel = artifact('churn-model', 'Churn Predictor v4') {
        props registry: 'MLflow', auc: 0.89
    }
    def retentionDash = dashboard('retention-dash', 'Retention Executive BI') {
        description 'Daily churn risk cohorts for customer success'
    }

    element('eval-stage').trains(churnModel, 'Promotes champion')
    churnModel.serves(retentionDash, 'Batch scores')
    retentionDash.monitors(featureStore, 'Tracks drift alerts')
}
