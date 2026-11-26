def m = loadModel('model.groovy')
def v = loadViews('views.groovy', m)

render(v, 'end-to-end', 'end-to-end.html')
renderAll(v, 'index.html')
