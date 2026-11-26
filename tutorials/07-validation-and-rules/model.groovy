model('Governed Architecture') {
    vocabulary('governed') {
        elementKind('service') {
            allows 'module'
            validate { el ->
                el.prop('owner') ? null : "Service '${el.id()}' must define an 'owner' property"
            }
        }
        elementKind('module')
        elementKind('datastore') {
            validate { el ->
                if (el.hasTag('pii') && !(el.prop('retentionDays') instanceof Number)) {
                    return "PII datastore '${el.id()}' must declare numeric 'retentionDays'"
                }
                null
            }
        }

        relationKind('writesTo')
    }

    def auth = service('auth', 'Auth Service') {
        props owner: 'identity-team', tier: 'critical'
        module('jwt', 'JWT Signer')
    }

    def usersDb = datastore('users-db', 'Users DB') {
        tags 'pii'
        props owner: 'identity-team', retentionDays: 365
    }

    auth.writesTo(usersDb, 'Stores user profiles')
}
