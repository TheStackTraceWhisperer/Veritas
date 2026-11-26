def m = loadModel('model.groovy')
def v = loadViews('views.groovy', m)

renderAll(v, 'index.html')
