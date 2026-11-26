def m = loadModel('model.groovy')
def v = loadViews('views.groovy', m)

render(v, 'landscape', 'landscape.html')
renderAll(v, 'index.html')
